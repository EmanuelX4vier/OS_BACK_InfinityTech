# 🏛️ Arquitetura, Padrões GoF, Extensão e ADRs — InfinityTech OS

## 1. Visão Arquitetural

O **InfinityTech OS** segue uma **Arquitetura em Camadas** desacoplada sobre **Java 21** e **Spring Boot 4.0.5**, garantindo separação clara entre transporte HTTP, regras de negócio, padrões comportamentais/criacionais/estruturais e persistência relacional:

```
[ Cliente HTTP / Swagger / Postman ]
                 │
                 ▼
┌─────────────────────────────────┐
│   Controller (REST + DTOs)      │  OrderServiceController, AuthController, etc.
└────────────────┬────────────────┘
                 │
                 ▼
┌─────────────────────────────────┐
│   Service (Regras & Segurança)  │  OrderServiceManagerImpl (@Transactional, RBAC)
└───────┬────────────────┬────────┘
        │                │
        ▼                ▼
┌───────────────┐ ┌───────────────────────────────────────────────────┐
│  Repository   │ │  Pattern (GoF)                                    │
│  (Spring JPA) │ │  • Strategy: OrcamentoStrategyResolver            │
│  + Lock Pess. │ │  • Factory Method: OrderServiceItemFactory        │
└───────┬───────┘ │  • Facade: OrderClosingFacade                     │
        │         │  • Observer: OrderCompletionPublisher             │
        ▼         └───────────────────────────────────────────────────┘
┌───────────────┐
│  PostgreSQL   │
└───────────────┘
```

### Divisão de Pacotes (`com.infinity.os`)
- **`config` / `security`**: Filtro JWT stateless (`JwtAuthenticationFilter`), configuração Spring Security e `AdminBootstrap`.
- **`controller`**: Endpoints REST enxutos que delegam imediatamente para interfaces da camada de serviço.
- **`dto` / `mapper`**: Contratos imutáveis (`record`) de entrada e saída, evitando exposição direta de entidades JPA.
- **`entity` / `types`**: Modelos persistentes (`OrderService`, `OrderServiceItem`, `OrderServiceCompletion`, `Client`, `Equip`, `Produ`, `User`) e enums de estado/perfil (`OrderStatus`, `OrderServiceItemType`, `Functions`).
- **`service`**: Orquestração transacional, validação de máquina de estados e controle de acesso por perfil (`requireRole`).
- **`pattern`**: Encapsulamento explícito dos 4 padrões GoF aplicados ao domínio de Ordem de Serviço.
- **`exception`**: Exceções de domínio (`OrderBusinessException`, `OrderAccessDeniedException`) tratadas globalmente com respostas HTTP semânticas (`400`, `403`, `404`).

---

## 2. Padrões de Projeto GoF Aplicados

### 2.1 Strategy (`com.infinity.os.pattern.strategy`)
- **Problema:** O cálculo do valor final do orçamento e o limite financeiro que exige aprovação da gerência (`FIN`) variam conforme a modalidade de atendimento da OS (comum, urgente ou contrato corporativo). Concentrar `if/else` dentro de `OrderServiceManagerImpl` violaria o Princípio Aberto/Fechado (OCP).
- **Solução:**
  - `OrcamentoStrategy`: interface que define `nome()`, `prioridade()`, `aplicavel(OrderService)`, `calcularTotal(BigDecimal)` e `limiteAprovacaoFinanceira()`.
  - Implementações concretas:
    - `OrcamentoPadraoStrategy`: fator `1.00`, alçada de R$ 500,00 (fallback padrão).
    - `OrcamentoPrioritarioStrategy`: acréscimo de 10% (`1.10`) para OS com marcador `[PRIORITARIO]`, alçada de R$ 1.000,00.
    - `OrcamentoCorporativoStrategy`: desconto de 5% (`0.95`) para OS com marcador `[CORPORATIVO]`, alçada de R$ 2.000,00.
  - `OrcamentoStrategyResolver`: seleciona automaticamente a estratégia aplicável de maior prioridade injetada pelo Spring.

### 2.2 Factory Method (`com.infinity.os.pattern.factory`)
- **Problema:** Uma OS aceita três tipos heterogêneos de itens (`PRODUTO`, `SERVICO`, `MATERIAL`), cada um com regras próprias de validação, vinculação de estoque e precificação.
- **Solução:**
  - `OrderServiceItemCreator`: classe abstrata com o método fábrica `criarItem(OrderService, OrderServiceItemRequestDTO)` e template de validação comum.
  - Criadores concretos:
    - `ProdutoItemCreator`: exige `codigoProduto`, consulta `ProduRepository`, valida `valorDeVenda` e impõe nome e preço oficiais do cadastro.
    - `ServicoItemCreator`: cria item de mão de obra a partir de descrição e valor unitário informados.
    - `MaterialItemCreator`: cria item de insumo com vínculo opcional a produto cadastrado.
  - `OrderServiceItemFactory`: indexa os criadores por `OrderServiceItemType` e despacha a criação sem acoplar o serviço às subclasses.

### 2.3 Facade (`com.infinity.os.pattern.facade`)
- **Problema:** O encerramento de uma OS exige múltiplas operações coordenadas: validar estado `EM_ANDAMENTO` e identidade do técnico responsável, garantir idempotência caso a conclusão já exista, atualizar `orderStatus` para `CONCLUIDO`, gravar `dataConclusao`, persistir `OrderServiceCompletion` e disparar notificações.
- **Solução:**
  - `OrderClosingFacade.fechar(OrderService, User, String)` encapsula todo esse subsistema em uma única operação transacional (`@Transactional`), mantendo `OrderServiceManagerImpl` limpo e focado no fluxo geral.

### 2.4 Observer (`com.infinity.os.pattern.observer`)
- **Problema:** Ao concluir uma OS, diferentes componentes podem precisar reagir ao evento (ex.: notificar o cliente, registrar auditoria, integrar faturamento) sem acoplar o núcleo de fechamento a canais externos.
- **Solução:**
  - `OrderCompletedEvent` (`record` imutável com `orderId`, `clientId`, `technicianId`, `observacao` e `concluidaEm`).
  - `OrderCompletionSubject` e `OrderCompletionPublisher`: gerenciam inscrição (`attach`/`detach`) e notificam observadores com **isolamento de falhas** (se um observador lançar exceção, os demais continuam sendo notificados sem quebrar a transação principal).
  - `ClientNotificationObserver`: implementação concreta que registra o envio da notificação de conclusão ao cliente.

---

## 3. Extensão Demonstrável (Princípio Aberto/Fechado — OCP)

Para comprovar a extensibilidade da arquitetura sem alterar uma única linha de `OrderServiceManagerImpl`:
- **Ponto de Extensão:** Interface `OrcamentoStrategy` (e lista injetada no `OrcamentoStrategyResolver`).
- **Como estender:** Basta declarar uma nova classe `@Component` implementando `OrcamentoStrategy` (por exemplo, uma política `[GARANTIA]` com 50% de desconto e alçada de R$ 5.000,00).
- **Prova Automatizada:** O teste `OrderServiceManagerTest.submitBudget_extensaoDoStrategy_novaPoliticaSemAlterarOManager` registra uma nova política em tempo de execução e valida que `OrderServiceManagerImpl` passa a aplicá-la automaticamente sem recompilação ou modificação da classe de serviço.

---

## 4. Registros de Decisão Arquitetural (ADRs)

### ADR-001 — Controle de Acesso por Perfil na Camada de Serviço
- **Contexto:** Diferentes atores (`ATENDIMENTO`, `FIN`, `TEC`, `ADM`) operam etapas distintas do ciclo de vida da OS.
- **Decisão:** Centralizar a verificação de permissões na camada de serviço (`OrderServiceManagerImpl.requireRole` e validação de técnico responsável) lançando `OrderAccessDeniedException` (HTTP 403) ou `OrderBusinessException` (HTTP 400).
- **Consequências:** Garante que regras de autorização sejam testáveis unitariamente sem depender apenas de anotações web e protege o domínio independentemente do ponto de entrada.

### ADR-002 — Uso de Lock Pessimista (`findByIdForUpdate`) em Transições de Estado
- **Contexto:** Duas requisições simultâneas (ex.: dois cliques seguidos no fechamento ou alteração concorrente de status) poderiam gerar condições de corrida na máquina de estados da OS.
- **Decisão:** Utilizar consulta com lock pessimista (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) em `OrderServiceRepository.findByIdForUpdate(Long)` dentro de métodos `@Transactional`.
- **Consequências:** Serializa alterações concorrentes na mesma OS no banco de dados, evitando transições inconsistentes.

### ADR-003 — Idempotência no Encerramento da OS via `OrderClosingFacade`
- **Contexto:** Instabilidades de rede ou reenvio de formulário pelo técnico podem causar múltiplas chamadas a `POST /orders/{id}/completion`.
- **Decisão:** Antes de alterar o estado ou publicar eventos, `OrderClosingFacade` verifica se a OS já está `CONCLUIDO` e busca o `OrderServiceCompletion` existente, retornando-o diretamente sem renotificar observadores.
- **Consequências:** Elimina duplicidade de registros de conclusão e impede envio repetido de alertas ao cliente.

### ADR-004 — Isolamento de Testes Unitários em Memória (Mockito) vs. Banco Externo
- **Contexto:** O ambiente de CI/avaliação pode executar `./mvnw test` sem uma instância PostgreSQL ativa.
- **Decisão:** Estruturar 45 testes unitários cobrindo regras de negócio, fluxos completos e todos os padrões GoF com Mockito em memória, mantendo o teste de carga completa de contexto Spring (`OSApplicationTests`) anotado com `@Disabled` para ambientes sem banco.
- **Consequências:** Execução determinística e instantânea (`< 5s`) da suíte completa de validação com `./mvnw test`.