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