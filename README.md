# 🚀 InfinityTech OS — API de Gerenciamento de Ordens de Serviço

Sistema backend em Java para controle completo do ciclo de vida de **Ordens de Serviço (OS)**, incluindo autenticação JWT, controle de acesso por perfil, gestão de clientes, equipamentos, estoque de produtos, orçamentos com políticas variáveis, execução técnica e registro idempotente de conclusão.

---

## 🎓 Identificação Acadêmica

- **Instituição:** Universidade Federal da Paraíba (UFPB) — Campus IV (Rio Tinto/PB)
- **Cursos:** Ciência da Computação / Sistemas de Informação
- **Disciplina:** Análise e Projeto de Sistemas (APS) — Semestre 2026.2 (Unidade III)
- **Professor:** Dr. Dorgival Netto
- **Tema:** Grupo 02 — Sistema de Ordem de Serviço

### 👥 Integrantes (Equipe 02)

<table>
  <tr>
    <td align="center">
      <a href="https://github.com/USUARIO-LETICIA">
        <img src="https://github.com/USUARIO-LETICIA.png" width="115px;" alt="Foto de Letícia da Costa Marreiro"/><br />
        <sub><b>Letícia da Costa Marreiro</b></sub>
      </a><br />
      <sub>Modelagem, Regras de Negócio, Padrões GoF, Testes e Docs</sub><br />
      <sub><i>leticia.costa@dcx.ufpb.br</i></sub>
    </td>
    <td align="center">
      <a href="https://github.com/USUARIO-EMANUEL">
        <img src="https://github.com/USUARIO-EMANUEL.png" width="115px;" alt="Foto de Emanuel Xavier"/><br />
        <sub><b>Emanuel Xavier</b></sub>
      </a><br />
      <sub>Arquitetura Base, Segurança JWT, Repositórios e Docker</sub><br />
      <sub><i>emanuel.xavier@dcx.ufp.br</i></sub>
    </td>
  </tr>
</table>

---

## 📚 Documentação do Projeto

Toda a documentação exigida para a entrega final está organizada na pasta `docs/`:

- 🏛️ [**Arquitetura, Padrões GoF, Extensão e ADRs**](docs/ARQUITETURA_E_ADRS.md)
- 📐 [**Diagrama de Classes UML**](docs/DIAGRAMA_CLASSES.md)
- 🔗 [**Matriz de Rastreabilidade (Requisitos × Código × Testes)**](docs/MATRIZ_RASTREABILIDADE.md)
- ✅ [**Relatório de Validação, Defeitos Intencionais e Dados de Demo**](docs/RELATORIO_VALIDACAO.md)
- 🤖 [**Declaração e Registro de Uso de Inteligência Artificial**](docs/USO_DE_IA.md)

---

## 🎯 Escopo Implementado e Desafio do Tema

### Origem e Evolução dos Requisitos
O projeto partiu do núcleo cadastral e de autenticação desenvolvido nas etapas parciais (usuários, clientes, equipamentos e produtos) e foi expandido na Etapa Final para contemplar o **módulo completo de Ordem de Serviço (`/orders`)**, incorporando o desafio específico do **Grupo 02**:
1. **Ciclo de vida controlado da OS** com máquina de estados (`ABERTO` -> `EM_ANALISE` -> `AGUARDANDO_APROVACAO_FINANCEIRA` / `AGUARDANDO_ORCAMENTO` -> `APROVADO` / `REJEITADO` -> `EM_ANDAMENTO` -> `CONCLUIDO`, além de `CANCELADO`), bloqueando transições inválidas.
2. **Itens heterogêneos de OS** (`PRODUTO`, `SERVICO`, `MATERIAL`) encapsulados via *Factory Method*.
3. **Políticas variáveis de orçamento** via *Strategy* (`PADRAO`, `PRIORITARIO`, `CORPORATIVO`), alterando cálculo de total e alçada de aprovação financeira.
4. **Separação de permissões por perfil** (`ATENDIMENTO`, `FIN`, `TEC`, `ADM`, `DEV`) verificada na camada de serviço (`OrderServiceManagerImpl`).
5. **Fechamento consistente e idempotente** via *Facade* + *Observer*: a conclusão atualiza a OS, persiste `OrderServiceCompletion` na mesma transação e notifica observadores apenas na primeira conclusão, evitando duplicidade de cobrança/notificação em chamadas repetidas.

### Casos de Uso Principais
- **UC01 — Autenticação e Gestão de Acesso:** Login com JWT + Refresh Token rotativo em cookie `HttpOnly` e cadastro de funcionários por perfil (`ADM`).
- **UC02 — Cadastro Base (Clientes, Equipamentos e Produtos):** CRUD paginado e busca de itens de estoque.
- **UC03 — Abertura, Triagem e Orçamento de Ordem de Serviço:** Abertura de OS por equipamento (`ATENDIMENTO`/`ADM`), vinculação de técnico (`TEC`), entrada em análise, adição de itens (`PRODUTO`, `SERVICO`, `MATERIAL`) e submissão de orçamento com cálculo via *Strategy*.
- **UC04 — Aprovação Financeira e Decisão do Cliente:** Liberação de orçamentos acima da alçada pelo perfil `FIN` (`AGUARDANDO_APROVACAO_FINANCEIRA` -> `AGUARDANDO_ORCAMENTO`) e registro da aprovação/rejeição do cliente pelo perfil `ATENDIMENTO`.
- **UC05 — Execução Técnica e Conclusão Idempotente:** Início e finalização do reparo exclusivos do técnico responsável atribuído à OS, com gravação única de conclusão (`OrderServiceCompletion`) e disparo de evento (`OrderCompletedEvent`).

### Regras de Negócio Implementadas
- **RN01 (Autorização por Perfil):** Apenas `ATENDIMENTO` (ou `ADM`) pode abrir OS, atribuir técnico e registrar decisão do cliente; apenas `FIN` (ou `ADM`) aprova orçamentos acima da alçada; apenas o `TEC` responsável atribuído pode iniciar execução e concluir a OS.
- **RN02 (Integridade na Triagem e Orçamento):** Uma OS só pode ser submetida para orçamento se estiver `EM_ANALISE`, possuir técnico responsável (`Functions.TEC`) e tiver ao menos 1 item lançado.
- **RN03 (Política Variável de Orçamento e Alçada):** O cálculo do total e o limite que exige aprovação financeira dependem da estratégia aplicada (`PADRAO`: 1,0x / limite R$ 500,00; `PRIORITARIO`: +10% / limite R$ 1.000,00; `CORPORATIVO`: -5% / limite R$ 2.000,00).
- **RN04 (Máquina de Estados e Bloqueio de Transições):** Operações fora do estado esperado lançam `OrderBusinessException` (HTTP 400); OS `CONCLUIDO` ou `CANCELADO` não pode ser cancelada.
- **RN05 (Consistência de Itens de Produto):** Itens do tipo `PRODUTO` exigem `codigoProduto` existente no estoque com `valorDeVenda` cadastrado, herdando nome e preço oficial do cadastro.
- **RN06 (Conclusão Atômica e Idempotente):** Concluir uma OS já `CONCLUIDO` retorna o `OrderServiceCompletion` existente sem gravar novo registro e sem disparar notificações duplicadas.

### Limitações Conhecidas
- `GET /clients` e `GET /clients/{id}` retornam `equips: []` no DTO para evitar serialização recursiva.
- A baixa automática de quantidade na tabela `products` ao fechar a OS está prevista como evolução futura (atualmente os itens ficam vinculados à OS e contabilizados no orçamento).

---

## 🛠 Tecnologias e Versões

| Tecnologia | Versão / Detalhe | Uso |
|---|---|---|
| **Java** | **21 (LTS)** | Linguagem principal |
| **Spring Boot** | **4.0.5** | Framework web, injeção de dependência e configuração |
| **Spring Security + JJWT** | **0.11.5** | Autenticação stateless (JWT HS256) e Refresh Token |
| **Spring Data JPA / Hibernate** | Jakarta Persistence | Mapeamento ORM, transações (`@Transactional`) e lock pessimista |
| **PostgreSQL** | 15+ | Banco de dados relacional em produção/desenvolvimento |
| **JUnit 5 + Mockito** | Spring Boot Test | 45 testes unitários automatizados em memória |
| **Maven Wrapper** | 3.9.14 (`./mvnw`) | Build e execução padronizada de testes |

---

## 🏗 Arquitetura e Padrões de Projeto

O sistema adota **Arquitetura em Camadas** (`controller` -> `service` -> `pattern` -> `repository` -> `entity`), com injeção de dependências por construtor:

- **Strategy (`com.infinity.os.pattern.strategy`):** `OrcamentoStrategy`, `OrcamentoPadraoStrategy`, `OrcamentoPrioritarioStrategy`, `OrcamentoCorporativoStrategy`, `OrcamentoStrategyResolver`.
- **Factory Method (`com.infinity.os.pattern.factory`):** `OrderServiceItemCreator` (operação abstrata `criarItem`), `ProdutoItemCreator`, `ServicoItemCreator`, `MaterialItemCreator`, `OrderServiceItemFactory`.
- **Observer (`com.infinity.os.pattern.observer`):** `OrderCompletionSubject`, `OrderCompletionPublisher`, `OrderCompletionObserver`, `ClientNotificationObserver`, `OrderCompletedEvent`.
- **Facade (`com.infinity.os.pattern.facade`):** `OrderClosingFacade`.

---

## ▶️ Como Executar e Testar

### 1. Executar os Testes Automatizados (sem necessidade de banco)
Os testes unitários rodam 100% em memória com repositórios mockados via Mockito:

```bash
# Linux / macOS / Git Bash
./mvnw test

# Windows (CMD / PowerShell)
mvnw.cmd test
```
Resultado esperado: **45 testes executados, 0 falhas, 0 erros** (1 teste de contexto completo `OSApplicationTests` permanece `@Disabled` para não exigir PostgreSQL no pipeline de unitários).

### 2. Executar a Aplicação Completa com PostgreSQL
Configure as variáveis de ambiente (ou arquivo `.env`) e inicie via Maven Wrapper:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/os
export DB_USER=postgres
export DB_PASSWORD=sua-senha
export JWT_SECRET=chave-secreta-com-pelo-menos-32-caracteres-aqui
export EMAIL_FU=admin@infinitytech.com
export SENHA_FU=admin123

./mvnw spring-boot:run
```
Na primeira inicialização, a classe `AdminBootstrap` cria automaticamente o usuário administrador (`ADM`) usando `EMAIL_FU` e `SENHA_FU`.

---

## 📡 Endpoints de Ordem de Serviço (`/orders`)

| Método | Rota | Perfil Permitido | Descrição |
|---|---|---|---|
| `POST` | `/orders` | `ATENDIMENTO`, `ADM` | Abre uma nova OS (`ABERTO`) |
| `PATCH` | `/orders/{id}/technician/{technicianId}` | `ATENDIMENTO`, `ADM` | Atribui técnico (`TEC`) à OS |
| `PATCH` | `/orders/{id}/analysis` | Autenticado | Inicia análise técnica (`EM_ANALISE`) |
| `POST` | `/orders/{id}/items` | Autenticado | Adiciona item (`PRODUTO`, `SERVICO`, `MATERIAL`) |
| `POST` | `/orders/{id}/budget` | Autenticado | Calcula orçamento (*Strategy*) e define próximo status |
| `POST` | `/orders/{id}/financial-approval` | `FIN`, `ADM` | Aprova orçamento acima da alçada |
| `POST` | `/orders/{id}/client-decision?approved=true` | `ATENDIMENTO`, `ADM` | Registra aprovação ou rejeição do cliente |
| `POST` | `/orders/{id}/execution` | `TEC` (responsável) | Inicia execução da OS (`EM_ANDAMENTO`) |
| `POST` | `/orders/{id}/completion` | `TEC` (responsável) | Conclui OS de forma idempotente (*Facade* + *Observer*) |
| `PATCH` | `/orders/{id}/cancel` | Autenticado | Cancela OS não concluída |