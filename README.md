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

| Integrante | Papel / Contribuição Principal | Contato Acadêmico |
|---|---|---|
| **Letícia da Costa Marreiro** | Modelagem de requisitos, regras de negócio da OS, padrões GoF (*Strategy*, *Factory Method*, *Observer*, *Facade*), testes unitários (JUnit 5 + Mockito) e documentação técnica | *leticia.costa@dcx.ufpb.br* |
| **Emanuel Xavier** | Arquitetura base Spring Boot, segurança JWT/Refresh Token, entidades, repositórios, cenários de demonstração e deploy Docker | *emanuel.xavier@dcx.ufpb.br* |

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

# 📐 Diagrama de Classes UML — InfinityTech OS

Este diagrama representa a estrutura atualizada do núcleo de **Ordens de Serviço**, evidenciando as entidades de domínio, contratos de repositório, camada de serviço e os **quatro padrões de projeto GoF** aplicados (*Strategy*, *Factory Method*, *Observer* e *Facade*).

```mermaid
classDiagram
    direction TB

    %% ==================== DOMÍNIO / ENTITIES ====================
    class User {
        -Long id
        -String nome
        -String email
        -String senha
        -Functions funcao
        -LocalDateTime dataCadastro
    }

    class Client {
        -Long id
        -String nome
        -String telefone
        -String endereco
        -LocalDateTime dataCadastro
    }

    class Equip {
        -String serial
        -Client client
        -String descricao
        -Status status
        -LocalDateTime dataCadastro
    }

    class Produ {
        -String codigo
        -String nome
        -String marca
        -Status status
        -Long quantidade
        -BigDecimal valorDeCompra
        -BigDecimal valorDeVenda
    }

    class OrderService {
        -Long orderId
        -Equip equip
        -Client client
        -String descricao
        -OrderStatus orderStatus
        -LocalDateTime dataCadastro
        -LocalDateTime dataAtualizacao
        -LocalDateTime dataConclusao
        -User atendenteResponsavel
        -User tecnicoResponsavel
        -List~OrderServiceItem~ itens
        -Long version
    }

    class OrderServiceItem {
        -Long itemId
        -OrderService orderService
        -Produ produ
        -String descricao
        -OrderServiceItemType tipo
        -Integer quantidade
        -BigDecimal valorUnitario
        -BigDecimal subTotal
    }

    class OrderServiceCompletion {
        -Long id
        -OrderService orderService
        -User technician
        -LocalDateTime dataConclusao
        -String observacao
    }

    class Functions {
        <<enumeration>>
        DEV
        TEC
        FIN
        ATENDIMENTO
        ADM
    }

    class OrderStatus {
        <<enumeration>>
        ABERTO
        EM_ANALISE
        AGUARDANDO_APROVACAO_FINANCEIRA
        AGUARDANDO_ORCAMENTO
        APROVADO
        EM_ANDAMENTO
        CONCLUIDO
        REJEITADO
        CANCELADO
    }

    class OrderServiceItemType {
        <<enumeration>>
        SERVICO
        PRODUTO
        MATERIAL
    }

    Client "1" --> "0..*" Equip : possui
    OrderService "0..*" --> "1" Equip : refere-se
    OrderService "0..*" --> "1" Client : pertence
    OrderService "0..*" --> "1" User : atendenteResponsavel
    OrderService "0..*" --> "0..1" User : tecnicoResponsavel
    OrderService "1" *-- "0..*" OrderServiceItem : compõe
    OrderServiceItem "0..*" --> "0..1" Produ : vincula
    OrderService "1" -- "0..1" OrderServiceCompletion : registra conclusão
    User --> Functions
    OrderService --> OrderStatus
    OrderServiceItem --> OrderServiceItemType

    %% ==================== SERVIÇO & REPOSITÓRIOS ====================
    class OrderServiceController {
        -OrderServiceManager service
        +create(OrderServiceRequestDTO) ResponseEntity
        +assignTechnician(Long, Long) ResponseEntity
        +startAnalysis(Long) ResponseEntity
        +addItem(Long, OrderServiceItemRequestDTO) ResponseEntity
        +submitBudget(Long) ResponseEntity
        +approveFinancial(Long) ResponseEntity
        +clientDecision(Long, boolean) ResponseEntity
        +startExecution(Long) ResponseEntity
        +complete(Long, OrderServiceCompletionDTO) ResponseEntity
        +cancel(Long) ResponseEntity
    }

    class OrderServiceManager {
        <<interface>>
        +createOrder(OrderServiceRequestDTO) OrderServiceResponseDTO
        +assignTechnician(Long, Long) OrderServiceResponseDTO
        +startAnalysis(Long) OrderServiceResponseDTO
        +addItem(Long, OrderServiceItemRequestDTO) void
        +submitBudget(Long) OrderServiceResponseDTO
        +approveFinancialBudget(Long) OrderServiceResponseDTO
        +clientDecision(Long, boolean) OrderServiceResponseDTO
        +startExecution(Long) OrderServiceResponseDTO
        +completeOrder(Long, OrderServiceCompletionDTO) OrderServiceCompletion
        +cancelOrder(Long) OrderServiceResponseDTO
    }

    class OrderServiceManagerImpl {
        -OrderServiceRepository orderRepository
        -OrderServiceItemRepository itemRepository
        -EquipRepository equipRepository
        -UserRepository userRepository
        -OrderServiceItemFactory itemFactory
        -OrcamentoStrategyResolver strategyResolver
        -OrderClosingFacade closingFacade
        -requireRole(Functions...) User
        -requireStatus(OrderService, OrderStatus) void
    }

    class OrderServiceRepository {
        <<interface>>
        +findByIdForUpdate(Long) Optional~OrderService~
    }

    class OrderServiceItemRepository {
        <<interface>>
        +findByOrderServiceOrderId(Long) List~OrderServiceItem~
    }

    class OrderServiceCompletionRepository {
        <<interface>>
        +findByOrderServiceOrderId(Long) Optional~OrderServiceCompletion~
        +existsByOrderServiceOrderId(Long) boolean
    }

    OrderServiceController --> OrderServiceManager
    OrderServiceManager <|.. OrderServiceManagerImpl
    OrderServiceManagerImpl --> OrderServiceRepository
    OrderServiceManagerImpl --> OrderServiceItemRepository

    %% ==================== PADRÃO 1: STRATEGY ====================
    class OrcamentoStrategy {
        <<interface>>
        +nome() String
        +prioridade() int
        +aplicavel(OrderService) boolean
        +calcularTotal(BigDecimal) BigDecimal
        +limiteAprovacaoFinanceira() BigDecimal
        +exigeAprovacaoFinanceira(BigDecimal) boolean
    }

    class OrcamentoPadraoStrategy {
        +LIMITE = 500.00
        +calcularTotal(BigDecimal) BigDecimal
    }

    class OrcamentoPrioritarioStrategy {
        +TAXA_URGENCIA = 1.10
        +LIMITE = 1000.00
        +calcularTotal(BigDecimal) BigDecimal
    }

    class OrcamentoCorporativoStrategy {
        +FATOR_DESCONTO = 0.95
        +LIMITE = 2000.00
        +calcularTotal(BigDecimal) BigDecimal
    }

    class OrcamentoStrategyResolver {
        -List~OrcamentoStrategy~ strategies
        +resolve(OrderService) OrcamentoStrategy
    }

    OrcamentoStrategy <|.. OrcamentoPadraoStrategy
    OrcamentoStrategy <|.. OrcamentoPrioritarioStrategy
    OrcamentoStrategy <|.. OrcamentoCorporativoStrategy
    OrcamentoStrategyResolver o--> "1..*" OrcamentoStrategy
    OrderServiceManagerImpl --> OrcamentoStrategyResolver

    %% ==================== PADRÃO 2: FACTORY METHOD ====================
    class OrderServiceItemCreator {
        <<abstract>>
        #ProduRepository produRepository
        +tipo()* OrderServiceItemType
        #criarItem(OrderService, OrderServiceItemRequestDTO)* OrderServiceItem
        +criar(OrderService, OrderServiceItemRequestDTO) OrderServiceItem
    }

    class ProdutoItemCreator {
        +tipo() OrderServiceItemType
        #criarItem(OrderService, OrderServiceItemRequestDTO) OrderServiceItem
    }

    class ServicoItemCreator {
        +tipo() OrderServiceItemType
        #criarItem(OrderService, OrderServiceItemRequestDTO) OrderServiceItem
    }

    class MaterialItemCreator {
        +tipo() OrderServiceItemType
        #criarItem(OrderService, OrderServiceItemRequestDTO) OrderServiceItem
    }

    class OrderServiceItemFactory {
        -Map~OrderServiceItemType, OrderServiceItemCreator~ creators
        +criar(OrderService, OrderServiceItemRequestDTO) OrderServiceItem
    }

    OrderServiceItemCreator <|-- ProdutoItemCreator
    OrderServiceItemCreator <|-- ServicoItemCreator
    OrderServiceItemCreator <|-- MaterialItemCreator
    OrderServiceItemFactory o--> "1..*" OrderServiceItemCreator
    OrderServiceManagerImpl --> OrderServiceItemFactory

    %% ==================== PADRÃO 3 E 4: FACADE + OBSERVER ====================
    class OrderClosingFacade {
        -OrderServiceRepository orderRepository
        -OrderServiceCompletionRepository completionRepository
        -OrderCompletionSubject completionSubject
        +fechar(OrderService, User, String) OrderServiceCompletion
    }

    class OrderCompletionSubject {
        <<interface>>
        +attach(OrderCompletionObserver) void
        +detach(OrderCompletionObserver) void
        +notifyObservers(OrderCompletedEvent) void
    }

    class OrderCompletionPublisher {
        -List~OrderCompletionObserver~ observers
        +attach(OrderCompletionObserver) void
        +detach(OrderCompletionObserver) void
        +notifyObservers(OrderCompletedEvent) void
    }

    class OrderCompletionObserver {
        <<interface>>
        +onOrderCompleted(OrderCompletedEvent) void
    }

    class ClientNotificationObserver {
        +onOrderCompleted(OrderCompletedEvent) void
    }

    class OrderCompletedEvent {
        <<record>>
        +Long orderId
        +Long clientId
        +Long technicianId
        +String observacao
        +LocalDateTime concluidaEm
    }

    OrderServiceManagerImpl --> OrderClosingFacade
    OrderClosingFacade --> OrderServiceRepository
    OrderClosingFacade --> OrderServiceCompletionRepository
    OrderClosingFacade --> OrderCompletionSubject
    OrderCompletionSubject <|.. OrderCompletionPublisher
    OrderCompletionPublisher o--> "0..*" OrderCompletionObserver
    OrderCompletionObserver <|.. ClientNotificationObserver
    OrderCompletionPublisher ..> OrderCompletedEvent : publica
```

# 🔗 Matriz de Rastreabilidade — InfinityTech OS

Esta matriz conecta os **Casos de Uso**, **Regras de Negócio (RN01 a RN07)**, **Classes/Métodos de Implementação**, **Testes Automatizados (JUnit 5)** e **Cenários de Demonstração**.

| Caso de Uso | Regra de Negócio | Implementação (Classe / Método / Arquivo) | Testes Automatizados (JUnit 5) | Evidência de Demonstração |
|---|---|---|---|---|
| **UC03 / UC04** Abertura, Triagem e Aprovação de OS | **RN01 — Separação de Perfis (Atendimento e Financeiro):** Apenas `ATENDIMENTO` (ou `ADM`) abre OS, atribui técnico e registra decisão do cliente. Apenas `FIN` (ou `ADM`) aprova orçamentos acima da alçada. | `OrderServiceManagerImpl.requireRole()`<br>`createOrder()`, `assignTechnician()`, `approveFinancialBudget()`, `clientDecision()`<br>*(src/main/java/.../service/OrderServiceManagerImpl.java)* | `OrderServiceManagerTest`:<br>• `createOrder_comAtendimento_criaOsAberta`<br>• `createOrder_comAdm_ePermitido`<br>• `createOrder_comTecnico_negaAcesso`<br>• `assignTechnician_comFin_negaAcesso`<br>• `clientDecision_comTecnico_negaAcesso`<br>• `approveFinancialBudget_comAtendimento_negaAcesso`<br>• `approveFinancialBudget_comFin_liberaParaDecisaoDoCliente` | Chamada `POST /orders` ou `POST /orders/{id}/financial-approval` com token de perfil não autorizado retorna **HTTP 403 Forbidden** (`OrderAccessDeniedException`). |
| **UC03** Submissão de Orçamento | **RN02 — Pré-condições de Integridade do Orçamento:** Para submeter orçamento, a OS deve estar `EM_ANALISE`, possuir um técnico responsável (`Functions.TEC`) e ter pelo menos 1 item cadastrado. | `OrderServiceManagerImpl.submitBudget()` e `assignTechnician()`<br>*(src/main/java/.../service/OrderServiceManagerImpl.java)* | `OrderServiceManagerTest`:<br>• `assignTechnician_usuarioNaoTecnico_lancaRegraDeNegocio`<br>• `submitBudget_semItens_lancaRegraDeNegocio`<br>• `submitBudget_semTecnico_lancaRegraDeNegocio` | Tentar submeter orçamento de OS sem técnico ou sem itens retorna **HTTP 400 Bad Request** com mensagem explicativa. |
| **UC03 / UC04** Cálculo e Alçada de Orçamento | **RN03 — Política Variável de Orçamento (*Strategy*):** O valor total e a exigência de aprovação financeira variam conforme a estratégia resolvida (`PADRAO`: 1.0x, limite R$ 500,00; `PRIORITARIO`: 1.10x, limite R$ 1.000,00; `CORPORATIVO`: 0.95x, limite R$ 2.000,00). | `OrcamentoStrategy`, `OrcamentoStrategyResolver`, `OrcamentoPadraoStrategy`, `OrcamentoPrioritarioStrategy`, `OrcamentoCorporativoStrategy`<br>*(src/main/java/.../pattern/strategy/)* | `OrcamentoStrategyTest`:<br>• `padrao_fronteiraDo500` (500,00 vs 500,01)<br>• `prioritario_aplicaTaxaDeUrgenciaEAlcadaMaior`<br>• `corporativo_aplicaDescontoEAlcadaDe2000`<br>• `resolver_escolhePorMarcadorEUsaPadraoComoFallback`<br>`OrderServiceManagerTest`:<br>• `submitBudget_totalIgualAoLimite500_naoExigeAprovacaoFinanceira`<br>• `submitBudget_totalAcimaDoLimite_500e01_exigeAprovacaoFinanceira`<br>• `submitBudget_osPrioritaria_usaPoliticaPrioritaria`<br>• `submitBudget_extensaoDoStrategy_novaPoliticaSemAlterarOManager` | OS comum de R$ 500,00 vai direto para `AGUARDANDO_ORCAMENTO`; de R$ 500,01 vai para `AGUARDANDO_APROVACAO_FINANCEIRA`. OS com `[PRIORITARIO]` aplica +10% e limite de R$ 1.000,00. |
| **UC03 / UC04 / UC05** Ciclo de Vida da OS | **RN04 — Transições de Estado Permitidas e Proibidas:** A OS segue fluxo sequencial rigoroso; etapas fora de ordem ou cancelamento de OS já `CONCLUIDO`/`CANCELADO` são bloqueados. | `OrderServiceManagerImpl.requireStatus()`, `startAnalysis()`, `addItem()`, `startExecution()`, `cancelOrder()` e `OrderClosingFacade.fechar()` | `OrderServiceManagerTest`:<br>• `fluxoCompleto_dosPassosDaOs_ateConcluida`<br>• `startAnalysis_comOsAprovada_transicaoProibida`<br>• `approveFinancialBudget_semEstarAguardandoFinanceiro_transicaoProibida`<br>• `cancelOrder_osConcluida_naoPodeSerCancelada`<br>• `addItem_foraDeEmAnalise_transicaoProibida`<br>`OrderClosingFacadeTest`:<br>• `fechar_foraDeEmAndamento_transicaoProibida` | Tentar iniciar análise em OS já aprovada ou cancelar OS concluída retorna **HTTP 400 Bad Request** sem alterar o estado no PostgreSQL. |
| **UC03** Lançamento de Itens na OS | **RN05 — Criação Especializada de Itens (*Factory Method*):** Itens `PRODUTO` exigem produto existente no estoque com preço de venda cadastrado e utilizam nome/preço do cadastro; `SERVICO` e `MATERIAL` usam descrição e valor do DTO com produto opcional. | `OrderServiceItemCreator`, `ProdutoItemCreator`, `ServicoItemCreator`, `MaterialItemCreator`, `OrderServiceItemFactory`<br>*(src/main/java/.../pattern/factory/)* | `OrderServiceItemFactoryTest`:<br>• `produto_usaNomeEPrecoDoCadastro`<br>• `produto_semCodigo_lancaRegraDeNegocio`<br>• `produto_inexistente_lancaNotFound`<br>• `produto_semPrecoDeVenda_lancaRegraDeNegocio`<br>• `servico_usaDadosDoDtoSemProduto`<br>• `material_comProdutoVinculadoOpcional_mantemValorDoDto`<br>`OrderServiceManagerTest`:<br>• `addItem_produto_usaNomeEPrecoDoCadastro` | Lançamento de item `PRODUTO` ignora preço arbitrário enviado no JSON e aplica `valorDeVenda` oficial do produto no banco. |
| **UC05** Execução e Conclusão da OS | **RN06 — Exclusividade do Técnico Responsável:** Apenas o técnico (`Functions.TEC`) vinculado à OS pode iniciar sua execução (`EM_ANDAMENTO`) e registrar sua conclusão (`CONCLUIDO`). | `OrderServiceManagerImpl.startExecution()` e `OrderClosingFacade.fechar()`<br>*(src/main/java/.../pattern/facade/OrderClosingFacade.java)* | `OrderServiceManagerTest`:<br>• `startExecution_porTecnicoNaoResponsavel_negado`<br>• `startExecution_porAtendimento_negado`<br>• `completeOrder_porTecnicoNaoResponsavel_negado_eNaoNotifica`<br>`OrderClosingFacadeTest`:<br>• `fechar_porOutroTecnico_negado` | Outro técnico logado tentando executar ou concluir a OS recebe **HTTP 400 Bad Request** e nenhum evento de conclusão é disparado. |
| **UC05** Fechamento e Notificação | **RN07 — Conclusão Atômica e Idempotente (*Facade* + *Observer*):** A primeira conclusão persiste `OrderService` + `OrderServiceCompletion` na mesma transação (`@Transactional`) e notifica observadores isoladamente; chamadas repetidas retornam o registro existente sem duplicar efeitos. | `OrderClosingFacade.fechar()`, `OrderCompletionPublisher.notifyObservers()`, `ClientNotificationObserver.onOrderCompleted()`<br>*(src/main/java/.../pattern/facade/ e observer/)* | `OrderClosingFacadeTest`:<br>• `fechar_primeiraVez_concluiPersisteENotificaUmaVez`<br>• `fechar_segundaVez_devolveRegistroExistenteSemNotificar`<br>`OrderCompletionPublisherTest`:<br>• `notificaTodosOsObserversRegistrados`<br>• `observerRemovidoNaoRecebeMaisEventos`<br>• `falhaEmUmObserverNaoImpedeOsDemais`<br>`OrderServiceManagerTest`:<br>• `completeOrder_repetida_naoDuplicaRegistroNemNotificacao` | Chamar `POST /orders/{id}/completion` duas vezes seguidas retorna o mesmo `OrderServiceCompletion` (mesmo ID e timestamp) e gera apenas 1 log de notificação. |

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

# 🤖 Declaração e Registro de Uso de Inteligência Artificial

Em conformidade com a transparência acadêmica exigida na disciplina **Análise e Projeto de Sistemas (UFPB — 2026.2)**, a **Equipe 02 (Letícia da Costa Marreiro e Emanuel Xavier)** registra abaixo as ferramentas de Inteligência Artificial utilizadas como apoio durante o desenvolvimento, refatoração e validação do projeto **InfinityTech OS**, bem como as decisões críticas tomadas pela equipe.

---

## 1. Ferramentas Utilizadas
- **Claude (Anthropic):** Apoio na estruturação inicial dos pacotes de padrões GoF (`pattern.strategy`, `pattern.factory`, `pattern.observer`, `pattern.facade`) e na geração de casos de teste unitários em JUnit 5 + Mockito.
- **Google Gemini:** Apoio na revisão de coerência arquitetural, diagnóstico de estrutura de diretórios Maven (`src/main` vs. `src/test`), elaboração dos diagramas Mermaid e consolidação da documentação técnica final.

---

## 2. Registro das 3 Interações Mais Relevantes e Decisões da Equipe

### Interação 1 — Escolha e Aplicação dos Padrões GoF no Módulo de OS
- **Objetivo / Prompt resumido:** Identificar onde aplicar padrões comportamentais, criacionais e estruturais para resolver regras reais do domínio de Ordem de Serviço (alçadas de orçamento, tipos de itens e fechamento transacional) sem criar abstrações artificiais.
- **Resposta / Sugestão da IA:** Propôs separar o cálculo de orçamento em `OrcamentoStrategy`, a criação de itens em `OrderServiceItemFactory` e o fechamento em `OrderClosingFacade` + `OrderCompletionPublisher`.
- **O que a equipe aceitou, ajustou ou rejeitou:**
  - *Aceito:* A estruturação dos quatro padrões e o isolamento de falhas no `OrderCompletionPublisher`.
  - *Ajustado pela equipe:* Adaptamos os nomes das entidades, enums (`Functions`, `OrderStatus`, `OrderServiceItemType`) e métodos de repositório (`findByIdForUpdate`) para respeitar integralmente o modelo de dados já existente no banco PostgreSQL da equipe.

### Interação 2 — Construção de Testes Unitários 100% em Memória (Sem Banco Ativo)
- **Objetivo / Prompt resumido:** Criar uma suíte de testes automatizados capaz de validar toda a máquina de estados, permissões por perfil e padrões GoF via `./mvnw test` sem depender de uma instância PostgreSQL rodando.
- **Resposta / Sugestão da IA:** Gerou classes de teste com `@ExtendWith(MockitoExtension.class)` mockando repositórios JPA (`OrderServiceRepository`, `OrderServiceItemRepository`, `ProduRepository`, `UserRepository`) e simulando autenticação via `SecurityContextHolder`.
- **O que a equipe aceitou, ajustou ou rejeitou:**
  - *Aceito:* Os 45 cenários de teste unitário cobrindo caminhos felizes, valores de fronteira (R$ 500,00 vs. R$ 500,01), negação de acesso por perfil e idempotência.
  - *Corrigido pela equipe:* Durante a integração no IntelliJ, identificamos que `OrderServiceManagerImpl` havia sido duplicado no pacote `src/test/.../service`; corrigimos a alocação dos arquivos entre `src/main` e `src/test` e validamos os 45 testes verdes no Maven.

### Interação 3 — Documentação Técnica e Rastreabilidade para Entrega Final
- **Objetivo / Prompt resumido:** Organizar o `README.md`, o diagrama de classes UML em Mermaid, a matriz de rastreabilidade (Requisitos × Código × Testes) e os ADRs alinhados aos critérios de avaliação da disciplina.
- **Resposta / Sugestão da IA:** Estruturou os templates de documentação na pasta `docs/` conectando cada regra de negócio (`RN01` a `RN07`) às classes e métodos reais do repositório.
- **O que a equipe aceitou, ajustou ou rejeitou:**
  - *Revisado pela equipe:* Conferimos cada assinatura de método, rota HTTP, nome de classe de teste e composição oficial da equipe (**Letícia da Costa Marreiro** e **Emanuel Xavier**) antes do commit final no GitHub.

---

## 3. Termo de Responsabilidade Acadêmica
Declaramos que todo o código-fonte, testes automatizados e artefatos documentais presentes neste repositório foram **compreendidos, executados, depurados e validados pela equipe**, assumindo integral autoria e responsabilidade técnica pela entrega apresentada.