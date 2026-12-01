package com.infinity.os.service;

import com.infinity.os.dto.OrderServiceCompletionDTO;
import com.infinity.os.dto.OrderServiceItemRequestDTO;
import com.infinity.os.dto.OrderServiceRequestDTO;
import com.infinity.os.dto.OrderServiceResponseDTO;
import com.infinity.os.entity.*;
import com.infinity.os.exception.OrderAccessDeniedException;
import com.infinity.os.exception.OrderBusinessException;
import com.infinity.os.pattern.facade.OrderClosingFacade;
import com.infinity.os.pattern.factory.*;
import com.infinity.os.pattern.observer.OrderCompletedEvent;
import com.infinity.os.pattern.observer.OrderCompletionPublisher;
import com.infinity.os.pattern.strategy.*;
import com.infinity.os.repository.*;
import com.infinity.os.security.CustomUserDetails;
import com.infinity.os.types.Functions;
import com.infinity.os.types.OrderServiceItemType;
import com.infinity.os.types.OrderStatus;
import com.infinity.os.types.Status;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Roda 100% em memória: repositórios mockados, sem PostgreSQL e sem contexto Spring. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceManagerTest {

    private static final Long ORDER_ID = 10L;

    @Mock private OrderServiceRepository orderRepository;
    @Mock private OrderServiceItemRepository itemRepository;
    @Mock private OrderServiceCompletionRepository completionRepository;
    @Mock private EquipRepository equipRepository;
    @Mock private ProduRepository produRepository;
    @Mock private UserRepository userRepository;

    private final List<OrderCompletedEvent> eventos = new ArrayList<>();
    private OrderServiceManagerImpl manager;

    private User atendente;
    private User fin;
    private User adm;
    private User tecnico;
    private User outroTecnico;
    private Client cliente;
    private Equip equip;

    @BeforeEach
    void setUp() {
        atendente = user(1L, Functions.ATENDIMENTO);
        fin = user(2L, Functions.FIN);
        adm = user(3L, Functions.ADM);
        tecnico = user(5L, Functions.TEC);
        outroTecnico = user(6L, Functions.TEC);

        cliente = Client.builder().id(100L).nome("Cliente").telefone("1").endereco("Rua").build();
        equip = Equip.builder().serial("SN-1").client(cliente).descricao("Notebook").status(Status.AGUARDANDO).build();

        when(orderRepository.save(any(OrderService.class))).thenAnswer(inv -> inv.getArgument(0));
        when(itemRepository.save(any(OrderServiceItem.class))).thenAnswer(inv -> inv.getArgument(0));
        when(completionRepository.save(any(OrderServiceCompletion.class))).thenAnswer(inv -> inv.getArgument(0));

        manager = buildManager(List.of(
                new OrcamentoPadraoStrategy(),
                new OrcamentoPrioritarioStrategy(),
                new OrcamentoCorporativoStrategy()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ------------------------------------------------------------------ helpers

    private OrderServiceManagerImpl buildManager(List<OrcamentoStrategy> strategies) {
        OrderCompletionPublisher publisher = new OrderCompletionPublisher(new ArrayList<>());
        publisher.attach(eventos::add);

        OrderServiceItemFactory factory = new OrderServiceItemFactory(List.of(
                new ProdutoItemCreator(produRepository),
                new ServicoItemCreator(produRepository),
                new MaterialItemCreator(produRepository)));

        return new OrderServiceManagerImpl(
                orderRepository, itemRepository, equipRepository, userRepository,
                factory,
                new OrcamentoStrategyResolver(strategies),
                new OrderClosingFacade(orderRepository, completionRepository, publisher));
    }

    private User user(Long id, Functions funcao) {
        User u = User.builder().id(id).nome("u" + id).email("u" + id + "@x.com")
                .senha("s").funcao(funcao).build();
        when(userRepository.findById(id)).thenReturn(Optional.of(u));
        return u;
    }

    private void login(User u) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new CustomUserDetails(u), null, List.of()));
    }

    private OrderService order(OrderStatus status, User tec, String descricao) {
        OrderService o = OrderService.builder()
                .orderId(ORDER_ID).equip(equip).client(cliente).descricao(descricao)
                .orderStatus(status).atendenteResponsavel(atendente).tecnicoResponsavel(tec)
                .build();
        when(orderRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(o));
        return o;
    }

    private void itens(String... subtotais) {
        List<OrderServiceItem> lista = new ArrayList<>();
        for (String s : subtotais) {
            lista.add(OrderServiceItem.builder().subTotal(new BigDecimal(s)).build());
        }
        when(itemRepository.findByOrderServiceOrderId(ORDER_ID)).thenReturn(lista);
    }

    // ------------------------------------------------------- 1. caminhos válidos

    @Test
    void createOrder_comAtendimento_criaOsAberta() {
        login(atendente);
        when(equipRepository.findById("SN-1")).thenReturn(Optional.of(equip));

        OrderServiceResponseDTO dto = manager.createOrder(new OrderServiceRequestDTO("SN-1", "Não liga"));

        assertEquals(OrderStatus.ABERTO, dto.orderStatus());
        assertEquals(100L, dto.clientId());
        verify(orderRepository).save(any(OrderService.class));
    }

    @Test
    void createOrder_comAdm_ePermitido() {
        login(adm);
        when(equipRepository.findById("SN-1")).thenReturn(Optional.of(equip));

        OrderServiceResponseDTO dto = manager.createOrder(new OrderServiceRequestDTO("SN-1", "Não liga"));

        assertEquals(OrderStatus.ABERTO, dto.orderStatus());
    }

    @Test
    void fluxoCompleto_dosPassosDaOs_ateConcluida() {
        OrderService os = order(OrderStatus.ABERTO, null, "Tela quebrada");
        itens("100.00");

        login(atendente);
        manager.assignTechnician(ORDER_ID, tecnico.getId());
        manager.startAnalysis(ORDER_ID);
        assertEquals(OrderStatus.EM_ANALISE, os.getOrderStatus());

        manager.submitBudget(ORDER_ID);
        assertEquals(OrderStatus.AGUARDANDO_ORCAMENTO, os.getOrderStatus());

        manager.clientDecision(ORDER_ID, true);
        assertEquals(OrderStatus.APROVADO, os.getOrderStatus());

        login(tecnico);
        manager.startExecution(ORDER_ID);
        manager.completeOrder(ORDER_ID, new OrderServiceCompletionDTO("Troca de tela"));

        assertEquals(OrderStatus.CONCLUIDO, os.getOrderStatus());
        assertNotNull(os.getDataConclusao());
        assertEquals(1, eventos.size());
    }

    // ---------------------------------------- 2. autorização (Atendimento e FIN)

    @Test
    void createOrder_comTecnico_negaAcesso() {
        login(tecnico);

        assertThrows(OrderAccessDeniedException.class,
                () -> manager.createOrder(new OrderServiceRequestDTO("SN-1", "x")));

        verify(orderRepository, never()).save(any(OrderService.class));
    }

    @Test
    void assignTechnician_comFin_negaAcesso() {
        order(OrderStatus.ABERTO, null, "x");
        login(fin);

        assertThrows(OrderAccessDeniedException.class,
                () -> manager.assignTechnician(ORDER_ID, tecnico.getId()));

        verify(orderRepository, never()).save(any(OrderService.class));
    }

    @Test
    void assignTechnician_usuarioNaoTecnico_lancaRegraDeNegocio() {
        order(OrderStatus.ABERTO, null, "x");
        login(atendente);

        OrderBusinessException ex = assertThrows(OrderBusinessException.class,
                () -> manager.assignTechnician(ORDER_ID, fin.getId()));

        assertEquals("O usuário informado não é um técnico.", ex.getMessage());
    }

    @Test
    void clientDecision_comTecnico_negaAcesso() {
        order(OrderStatus.AGUARDANDO_ORCAMENTO, tecnico, "x");
        login(tecnico);

        assertThrows(OrderAccessDeniedException.class,
                () -> manager.clientDecision(ORDER_ID, true));

        verify(orderRepository, never()).save(any(OrderService.class));
    }

    @Test
    void approveFinancialBudget_comAtendimento_negaAcesso() {
        order(OrderStatus.AGUARDANDO_APROVACAO_FINANCEIRA, tecnico, "x");
        login(atendente);

        assertThrows(OrderAccessDeniedException.class,
                () -> manager.approveFinancialBudget(ORDER_ID));

        verify(orderRepository, never()).save(any(OrderService.class));
    }

    @Test
    void approveFinancialBudget_comFin_liberaParaDecisaoDoCliente() {
        OrderService os = order(OrderStatus.AGUARDANDO_APROVACAO_FINANCEIRA, tecnico, "x");
        login(fin);

        OrderServiceResponseDTO dto = manager.approveFinancialBudget(ORDER_ID);

        assertEquals(OrderStatus.AGUARDANDO_ORCAMENTO, dto.orderStatus());
        assertEquals(OrderStatus.AGUARDANDO_ORCAMENTO, os.getOrderStatus());
    }

    // ----------------------------------------- 3. valores de fronteira (R$ 500)

    @Test
    void submitBudget_totalIgualAoLimite500_naoExigeAprovacaoFinanceira() {
        OrderService os = order(OrderStatus.EM_ANALISE, tecnico, "Reparo");
        itens("500.00");

        manager.submitBudget(ORDER_ID);

        assertEquals(OrderStatus.AGUARDANDO_ORCAMENTO, os.getOrderStatus());
    }

    @Test
    void submitBudget_totalAcimaDoLimite_500e01_exigeAprovacaoFinanceira() {
        OrderService os = order(OrderStatus.EM_ANALISE, tecnico, "Reparo");
        itens("500.01");

        manager.submitBudget(ORDER_ID);

        assertEquals(OrderStatus.AGUARDANDO_APROVACAO_FINANCEIRA, os.getOrderStatus());
    }

    // --------------------------------------------- 4. violações de regra

    @Test
    void submitBudget_semItens_lancaRegraDeNegocio() {
        order(OrderStatus.EM_ANALISE, tecnico, "x");
        itens();

        assertThrows(OrderBusinessException.class, () -> manager.submitBudget(ORDER_ID));
        verify(orderRepository, never()).save(any(OrderService.class));
    }

    @Test
    void submitBudget_semTecnico_lancaRegraDeNegocio() {
        order(OrderStatus.EM_ANALISE, null, "x");
        itens("10.00");

        assertThrows(OrderBusinessException.class, () -> manager.submitBudget(ORDER_ID));
    }

    // ------------------------------------- 5. transição de status proibida

    @Test
    void startAnalysis_comOsAprovada_transicaoProibida() {
        OrderService os = order(OrderStatus.APROVADO, tecnico, "x");

        assertThrows(OrderBusinessException.class, () -> manager.startAnalysis(ORDER_ID));

        assertEquals(OrderStatus.APROVADO, os.getOrderStatus());
        verify(orderRepository, never()).save(any(OrderService.class));
    }

    @Test
    void approveFinancialBudget_semEstarAguardandoFinanceiro_transicaoProibida() {
        order(OrderStatus.EM_ANALISE, tecnico, "x");
        login(fin);

        assertThrows(OrderBusinessException.class, () -> manager.approveFinancialBudget(ORDER_ID));
    }

    @Test
    void cancelOrder_osConcluida_naoPodeSerCancelada() {
        order(OrderStatus.CONCLUIDO, tecnico, "x");

        assertThrows(OrderBusinessException.class, () -> manager.cancelOrder(ORDER_ID));
    }

    // ------------------------------------ 6. autorização na execução (técnico)

    @Test
    void startExecution_porTecnicoNaoResponsavel_negado() {
        OrderService os = order(OrderStatus.APROVADO, tecnico, "x");
        login(outroTecnico);

        assertThrows(OrderBusinessException.class, () -> manager.startExecution(ORDER_ID));

        assertEquals(OrderStatus.APROVADO, os.getOrderStatus());
    }

    @Test
    void startExecution_porAtendimento_negado() {
        order(OrderStatus.APROVADO, tecnico, "x");
        login(atendente);

        assertThrows(OrderBusinessException.class, () -> manager.startExecution(ORDER_ID));
    }

    @Test
    void completeOrder_porTecnicoNaoResponsavel_negado_eNaoNotifica() {
        order(OrderStatus.EM_ANDAMENTO, tecnico, "x");
        login(outroTecnico);

        assertThrows(OrderBusinessException.class,
                () -> manager.completeOrder(ORDER_ID, new OrderServiceCompletionDTO("obs")));

        assertTrue(eventos.isEmpty());
        verify(completionRepository, never()).save(any(OrderServiceCompletion.class));
    }

    // ------------------------------------------------ 7. idempotência (Observer)

    @Test
    void completeOrder_repetida_naoDuplicaRegistroNemNotificacao() {
        order(OrderStatus.EM_ANDAMENTO, tecnico, "x");
        login(tecnico);

        OrderServiceCompletion primeira =
                manager.completeOrder(ORDER_ID, new OrderServiceCompletionDTO("Concluído"));
        when(completionRepository.findByOrderServiceOrderId(ORDER_ID)).thenReturn(Optional.of(primeira));

        OrderServiceCompletion segunda =
                manager.completeOrder(ORDER_ID, new OrderServiceCompletionDTO("Concluído"));

        assertSame(primeira, segunda);
        assertEquals(1, eventos.size());
        assertEquals(ORDER_ID, eventos.get(0).orderId());
        verify(completionRepository, times(1)).save(any(OrderServiceCompletion.class));
    }

    // ------------------------------------------------ 8. Strategy no fluxo real

    @Test
    void submitBudget_osPrioritaria_usaPoliticaPrioritaria() {
        // 600,00 passaria de 500 na política padrão; na prioritária vira 660,00 (limite 1000).
        OrderService os = order(OrderStatus.EM_ANALISE, tecnico, "[PRIORITARIO] Servidor parado");
        itens("600.00");

        OrderServiceResponseDTO dto = manager.submitBudget(ORDER_ID);

        assertEquals(OrderStatus.AGUARDANDO_ORCAMENTO, os.getOrderStatus());
        assertEquals(0, new BigDecimal("660.00").compareTo(dto.valorTotal()));
    }

    @Test
    void submitBudget_extensaoDoStrategy_novaPoliticaSemAlterarOManager() {
        // Nova política criada só no teste: OrderServiceManagerImpl não muda.
        OrcamentoStrategy garantia = new OrcamentoStrategy() {
            public String nome() { return "GARANTIA"; }
            public int prioridade() { return 100; }
            public boolean aplicavel(OrderService o) { return OrcamentoStrategy.descricaoContem(o, "[GARANTIA]"); }
            public BigDecimal calcularTotal(BigDecimal s) { return s.multiply(new BigDecimal("0.50")); }
            public BigDecimal limiteAprovacaoFinanceira() { return new BigDecimal("5000.00"); }
        };
        OrderServiceManagerImpl estendido = buildManager(List.of(
                new OrcamentoPadraoStrategy(), new OrcamentoPrioritarioStrategy(), garantia));

        OrderService os = order(OrderStatus.EM_ANALISE, tecnico, "[GARANTIA] Placa-mãe");
        itens("3000.00");

        OrderServiceResponseDTO dto = estendido.submitBudget(ORDER_ID);

        assertEquals(OrderStatus.AGUARDANDO_ORCAMENTO, os.getOrderStatus());
        assertEquals(0, new BigDecimal("1500.00").compareTo(dto.valorTotal()));
    }

    // -------------------------------------------------- 9. Factory no fluxo real

    @Test
    void addItem_produto_usaNomeEPrecoDoCadastro() {
        order(OrderStatus.EM_ANALISE, tecnico, "x");
        Produ produ = Produ.builder().codigo("P1").nome("SSD 480GB").marca("M")
                .status(Status.DISPONIVEL).valorDeVenda(new BigDecimal("250.00")).build();
        when(produRepository.findById("P1")).thenReturn(Optional.of(produ));

        manager.addItem(ORDER_ID, new OrderServiceItemRequestDTO(
                OrderServiceItemType.PRODUTO, "P1", "ignorado", 2, new BigDecimal("1.00")));

        ArgumentCaptor<OrderServiceItem> captor = ArgumentCaptor.forClass(OrderServiceItem.class);
        verify(itemRepository).save(captor.capture());
        OrderServiceItem item = captor.getValue();
        assertEquals("SSD 480GB", item.getDescricao());
        assertEquals(0, new BigDecimal("500.00").compareTo(item.getSubTotal()));
    }

    @Test
    void addItem_foraDeEmAnalise_transicaoProibida() {
        order(OrderStatus.ABERTO, tecnico, "x");

        assertThrows(OrderBusinessException.class, () -> manager.addItem(ORDER_ID,
                new OrderServiceItemRequestDTO(OrderServiceItemType.SERVICO, null, "Mão de obra", 1, new BigDecimal("80.00"))));

        verify(itemRepository, never()).save(any(OrderServiceItem.class));
    }
}
