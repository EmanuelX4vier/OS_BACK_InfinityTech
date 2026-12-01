package com.infinity.os.service;

import com.infinity.os.dto.*;
import com.infinity.os.entity.*;
import com.infinity.os.exception.*;
import com.infinity.os.pattern.facade.OrderClosingFacade;
import com.infinity.os.pattern.factory.OrderServiceItemFactory;
import com.infinity.os.pattern.strategy.OrcamentoStrategy;
import com.infinity.os.pattern.strategy.OrcamentoStrategyResolver;
import com.infinity.os.repository.*;
import com.infinity.os.security.CustomUserDetails;
import com.infinity.os.types.*;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderServiceManagerImpl implements OrderServiceManager {

    // A ordem dos campos define a ordem do construtor gerado pelo Lombok
    // (o OrderServiceManagerTest instancia a classe por esse construtor).
    private final OrderServiceRepository orderRepository;
    private final OrderServiceItemRepository itemRepository;
    private final EquipRepository equipRepository;
    private final UserRepository userRepository;
    private final OrderServiceItemFactory itemFactory;            // Factory Method
    private final OrcamentoStrategyResolver strategyResolver;     // Strategy
    private final OrderClosingFacade closingFacade;               // Facade (+ Observer)

    private User currentUser() {
        CustomUserDetails principal = (CustomUserDetails)
                SecurityContextHolder.getContext()
                        .getAuthentication().getPrincipal();

        return userRepository.findById(principal.getId())
                .orElseThrow(UserNotFoundException::new);
    }

    /** Usuário logado precisa ter um dos perfis informados ou ser ADM. */
    private User requireRole(Functions... allowed) {
        User user = currentUser();

        if (user.getFuncao() == Functions.ADM ||
                Arrays.asList(allowed).contains(user.getFuncao())) {
            return user;
        }

        String perfis = Arrays.stream(allowed)
                .map(Functions::name)
                .collect(Collectors.joining(", "));

        throw new OrderAccessDeniedException(
                "Acesso negado: operação restrita aos perfis " + perfis + " ou ADM."
        );
    }

    private OrderService findOrder(Long id) {
        return orderRepository.findByIdForUpdate(id)
                .orElseThrow(OrderNotFoundException::new);
    }

    private void requireStatus(OrderService order, OrderStatus expected) {
        if (order.getOrderStatus() != expected) {
            throw new OrderBusinessException(
                    "Operação inválida para o status atual da OS."
            );
        }
    }

    private BigDecimal subtotal(List<OrderServiceItem> itens) {
        return itens.stream()
                .map(OrderServiceItem::getSubTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private OrderServiceResponseDTO response(OrderService order) {
        BigDecimal subtotal = subtotal(
                itemRepository.findByOrderServiceOrderId(order.getOrderId())
        );

        // O valor total segue a política (Strategy) aplicável à OS.
        BigDecimal total = strategyResolver.resolve(order).calcularTotal(subtotal);

        return new OrderServiceResponseDTO(
                order.getOrderId(),
                order.getEquip().getSerial(),
                order.getClient().getId(),
                order.getDescricao(),
                order.getOrderStatus(),
                total,
                order.getDataCadastro(),
                order.getDataConclusao()
        );
    }

    @Override
    @Transactional
    public OrderServiceResponseDTO createOrder(OrderServiceRequestDTO dto) {

        User attendant = requireRole(Functions.ATENDIMENTO);

        Equip equip = equipRepository.findById(dto.serialEquip())
                .orElseThrow(EquipNotFoundException::new);

        OrderService order = OrderService.builder()
                .equip(equip)
                .client(equip.getClient())
                .descricao(dto.descricao())
                .orderStatus(OrderStatus.ABERTO)
                .atendenteResponsavel(attendant)
                .build();

        return response(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderServiceResponseDTO assignTechnician(
            Long orderId, Long technicianId) {

        requireRole(Functions.ATENDIMENTO);

        OrderService order = findOrder(orderId);

        User technician = userRepository.findById(technicianId)
                .orElseThrow(UserNotFoundException::new);

        if (technician.getFuncao() != Functions.TEC) {
            throw new OrderBusinessException(
                    "O usuário informado não é um técnico."
            );
        }

        if (order.getOrderStatus() != OrderStatus.ABERTO &&
                order.getOrderStatus() != OrderStatus.EM_ANALISE) {
            throw new OrderBusinessException(
                    "Não é possível alterar o técnico neste estágio."
            );
        }

        order.setTecnicoResponsavel(technician);

        return response(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderServiceResponseDTO startAnalysis(Long orderId) {

        OrderService order = findOrder(orderId);

        requireStatus(order, OrderStatus.ABERTO);

        order.setOrderStatus(OrderStatus.EM_ANALISE);

        return response(orderRepository.save(order));
    }

    @Override
    @Transactional
    public void addItem(Long orderId, OrderServiceItemRequestDTO dto) {

        OrderService order = findOrder(orderId);

        requireStatus(order, OrderStatus.EM_ANALISE);

        // Criação encapsulada por tipo (PRODUTO, SERVICO, MATERIAL).
        itemRepository.save(itemFactory.criar(order, dto));
    }

    @Override
    @Transactional
    public OrderServiceResponseDTO submitBudget(Long orderId) {

        OrderService order = findOrder(orderId);

        requireStatus(order, OrderStatus.EM_ANALISE);

        if (order.getTecnicoResponsavel() == null) {
            throw new OrderBusinessException(
                    "A OS precisa ter um técnico responsável."
            );
        }

        List<OrderServiceItem> itens =
                itemRepository.findByOrderServiceOrderId(orderId);

        if (itens.isEmpty()) {
            throw new OrderBusinessException(
                    "A OS precisa possuir pelo menos um item."
            );
        }

        OrcamentoStrategy strategy = strategyResolver.resolve(order);
        BigDecimal total = strategy.calcularTotal(subtotal(itens));

        // Acima da alçada da política: aguarda FIN/ADM. Senão, segue direto para o cliente.
        order.setOrderStatus(
                strategy.exigeAprovacaoFinanceira(total)
                        ? OrderStatus.AGUARDANDO_APROVACAO_FINANCEIRA
                        : OrderStatus.AGUARDANDO_ORCAMENTO
        );

        return response(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderServiceResponseDTO approveFinancialBudget(Long orderId) {

        requireRole(Functions.FIN);

        OrderService order = findOrder(orderId);

        requireStatus(order, OrderStatus.AGUARDANDO_APROVACAO_FINANCEIRA);

        // Liberado pelo financeiro: segue para a decisão do cliente.
        order.setOrderStatus(OrderStatus.AGUARDANDO_ORCAMENTO);

        return response(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderServiceResponseDTO clientDecision(
            Long orderId, boolean approved) {

        requireRole(Functions.ATENDIMENTO);

        OrderService order = findOrder(orderId);

        requireStatus(order, OrderStatus.AGUARDANDO_ORCAMENTO);

        order.setOrderStatus(
                approved
                        ? OrderStatus.APROVADO
                        : OrderStatus.REJEITADO
        );

        return response(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderServiceResponseDTO startExecution(Long orderId) {

        OrderService order = findOrder(orderId);

        requireStatus(order, OrderStatus.APROVADO);

        User user = currentUser();

        if (order.getTecnicoResponsavel() == null ||
                !order.getTecnicoResponsavel().getId().equals(user.getId())) {
            throw new OrderBusinessException(
                    "Somente o técnico responsável pode executar esta OS."
            );
        }

        order.setOrderStatus(OrderStatus.EM_ANDAMENTO);

        return response(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderServiceCompletion completeOrder(
            Long orderId, OrderServiceCompletionDTO dto) {

        OrderService order = findOrder(orderId);

        User technician = currentUser();

        // Facade: validações, conclusão, persistência e notificação (só na 1ª vez).
        return closingFacade.fechar(order, technician, dto.observacao());
    }

    @Override
    @Transactional
    public OrderServiceResponseDTO cancelOrder(Long orderId) {

        OrderService order = findOrder(orderId);

        if (order.getOrderStatus() == OrderStatus.CONCLUIDO ||
                order.getOrderStatus() == OrderStatus.CANCELADO) {
            throw new OrderBusinessException(
                    "Não é possível cancelar esta OS."
            );
        }

        order.setOrderStatus(OrderStatus.CANCELADO);

        return response(orderRepository.save(order));
    }
}