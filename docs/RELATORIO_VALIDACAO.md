# ✅ Relatório de Validação, Defeitos Intencionais e Roteiro de Demo

## 1. Suíte de Testes Automatizados

A validação automatizada foi construída com **JUnit 5** e **Mockito**, executando **45 testes unitários em memória** (sem dependência de banco de dados externo) via `./mvnw test`:

| Classe de Teste | Foco da Validação | Qtd. Testes | Status |
|---|---|---|---|
| `OrderServiceManagerTest` | Fluxo completo da OS, RBAC por perfil (`ATENDIMENTO`, `FIN`, `TEC`, `ADM`), fronteira R$ 500,00, bloqueio de transições inválidas, idempotência, extensão OCP do *Strategy* e integração com *Factory Method* | 24 | ✅ Passou |
| `OrcamentoStrategyTest` | Cálculo de valores e alçadas das estratégias `PADRAO`, `PRIORITARIO`, `CORPORATIVO` e resolução de prioridade | 8 | ✅ Passou |
| `OrderServiceItemFactoryTest` | Criação de `PRODUTO` (preço oficial e validações de estoque), `SERVICO` e `MATERIAL` | 6 | ✅ Passou |
| `OrderClosingFacadeTest` | Fechamento transacional, exclusividade do técnico responsável, bloqueio fora de `EM_ANDAMENTO` e idempotência | 4 | ✅ Passou |
| `OrderCompletionPublisherTest` | Inscrição/remoção de observadores (`attach`/`detach`) e isolamento de falhas entre observadores | 3 | ✅ Passou |
| `OSApplicationTests` | Smoke test de contexto Spring Boot completo (requer PostgreSQL ativo) | 1 | ⏭️ `@Disabled` |
| **Total** | **Suíte Automatizada Oficial (`./mvnw test`)** | **45 executados** | **0 falhas / 0 erros** |

---

## 2. Testes de Defeitos Intencionais (Prova de Proteção do Domínio)

Durante a validação, injetamos deliberadamente cenários de falha para comprovar que a arquitetura detecta e bloqueia inconsistências antes de persistir dados:

### Defeito Intencional 1 — Submissão de Orçamento sem Itens ou sem Técnico
- **Cenário provocado:** Tentativa de chamar `submitBudget(orderId)` em uma OS `EM_ANALISE` sem itens lançados ou sem técnico atribuído.
- **Comportamento esperado e validado:** A aplicação rejeita a transição lançando `OrderBusinessException` (HTTP 400) e garante via `verify(orderRepository, never()).save(...)` que o status permanece inalterado.
- **Testes correspondentes:** `submitBudget_semItens_lancaRegraDeNegocio` e `submitBudget_semTecnico_lancaRegraDeNegocio`.

### Defeito Intencional 2 — Manipulação de Preço de Produto e Duplicação de Conclusão
- **Cenário provocado:**
  1. Envio de item `PRODUTO` informando preço arbitrário (`R$ 1,00`) diferente do cadastro (`R$ 250,00`).
  2. Chamada duplicada de `completeOrder` para uma OS já finalizada.
- **Comportamento esperado e validado:**
  1. `ProdutoItemCreator` descarta o valor adulterado do DTO e aplica o `valorDeVenda` oficial do estoque (`R$ 500,00` para 2 unidades).
  2. `OrderClosingFacade` identifica que a OS já está `CONCLUIDO`, devolve o `OrderServiceCompletion` já gravado e não dispara eventos duplicados (`events.size() == 1`).
- **Testes correspondentes:** `addItem_produto_usaNomeEPrecoDoCadastro` e `completeOrder_repetida_naoDuplicaRegistroNemNotificacao`.

---

## 3. Revisão Crítica (Antes × Depois da Refatoração)

| Aspecto | Estado Inicial (Etapa Parcial) | Estado Final (Após Refatoração com Padrões GoF) |
|---|---|---|
| **Módulo de OS** | Entidades modeladas, mas sem fluxo completo de estados nem endpoints `/orders` operacionais. | Ciclo completo de 9 estados com máquina de transição protegida por lock pessimista. |
| **Cálculo de Orçamento** | Regra fixa sem diferenciação de modalidade ou alçada financeira. | Padrão **Strategy** com 3 políticas (`PADRAO`, `PRIORITARIO`, `CORPORATIVO`) extensível sem alterar o serviço. |
| **Criação de Itens** | Instanciação direta acoplada a validações condicionais. | Padrão **Factory Method** com criadores especializados por tipo (`PRODUTO`, `SERVICO`, `MATERIAL`). |
| **Encerramento e Eventos** | Risco de duplicidade em requisições repetidas e acoplamento com notificações. | Padrão **Facade** + **Observer** garantindo fechamento atômico, idempotente e desacoplado. |
| **Cobertura de Testes** | Apenas 1 teste de contexto desabilitado (`OSApplicationTests`). | **45 testes unitários automatizados** cobrindo regras, fronteiras, erros e padrões GoF. |

---

## 4. Dados de Demonstração e Roteiro Reproduzível

Para reproduzir o fluxo completo ponta a ponta com a API em execução (`./mvnw spring-boot:run`):

### Passo 1 — Autenticar como Administrador (`ADM`) e Cadastrar Equipe
- `POST /auth/login` com `EMAIL_FU` e `SENHA_FU` $\rightarrow$ obter `accessToken`.
- `POST /users` (com token `ADM`) para cadastrar:
  - Atendente (`funcao: "ATENDIMENTO"`)
  - Financeiro (`funcao: "FIN"`)
  - Técnico (`funcao: "TEC"`)

### Passo 2 — Cadastrar Cliente, Equipamento e Produto
- `POST /clients` $\rightarrow$ `{ "nome": "Empresa Alfa", "telefone": "83999990000", "endereco": "Av. Principal, 100" }`
- `POST /equips` $\rightarrow$ `{ "serial": "NB-2026-01", "clientId": 1, "descricao": "Notebook Dell Latitude" }`
- `POST /produ` $\rightarrow$ `{ "codigo": "SSD-480", "nome": "SSD 480GB NVMe", "marca": "Kingston", "quantidade": 10, "valorDeCompra": 180.00, "valorDeVenda": 280.00 }`

### Passo 3 — Executar Fluxo da Ordem de Serviço (`/orders`)
1. **Abertura (`ATENDIMENTO`):** `POST /orders` $\rightarrow$ `{ "equipSerial": "NB-2026-01", "descricao": "Troca de SSD e formatação" }` (Status: `ABERTO`).
2. **Atribuição (`ATENDIMENTO`):** `PATCH /orders/1/technician/{idTecnico}`.
3. **Análise e Itens:** `PATCH /orders/1/analysis` (Status: `EM_ANALISE`) $\rightarrow$ `POST /orders/1/items` adicionando `PRODUTO` (`SSD-480`, qtd `2` = `R$ 560,00`).
4. **Orçamento (`Strategy`):** `POST /orders/1/budget` $\rightarrow$ como `R$ 560,00 > R$ 500,00`, status muda para `AGUARDANDO_APROVACAO_FINANCEIRA`.
5. **Aprovação Financeira (`FIN`):** `POST /orders/1/financial-approval` $\rightarrow$ status muda para `AGUARDANDO_ORCAMENTO`.
6. **Aprovação do Cliente (`ATENDIMENTO`):** `POST /orders/1/client-decision?approved=true` $\rightarrow$ status muda para `APROVADO`.
7. **Execução e Conclusão Idempotente (`TEC`):** `POST /orders/1/execution` (`EM_ANDAMENTO`) $\rightarrow$ `POST /orders/1/completion` com `{ "observacao": "SSD instalado e sistema testado" }` (`CONCLUIDO`). Repetir a chamada de conclusão retorna o mesmo registro sem duplicar notificação.