package com.infinity.os.service;

import com.infinity.os.dto.*;
import com.infinity.os.entity.*;
import com.infinity.os.exception.*;
import com.infinity.os.repository.*;
import com.infinity.os.security.CustomUserDetails;
import com.infinity.os.types.*;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OrderServiceManagerImpl implements OrderServiceManager {

    private final OrderServiceRepository orderRepository;
    private final OrderServiceItemRepository itemRepository;
    private final OrderServiceCompletionRepository completionRepository;
    private final EquipRepository equipRepository;
    private final ProduRepository produRepository;
    private final UserRepository userRepository;

    private static final BigDecimal LIMITE_ORCAMENTO =
            new BigDecimal("500.00");

    private User currentUser() {
        CustomUserDetails principal = (CustomUserDetails)
                SecurityContextHolder.getContext()
                        .getAuthentication().getPrincipal();

        return userRepository.findById(principal.getId())
                .orElseThrow(UserNotFoundException::new);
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

    private OrderServiceResponseDTO response(OrderService order) {
        BigDecimal total = itemRepository
                .findByOrderServiceOrderId(order.getOrderId())
                .stream()
                .map(OrderServiceItem::getSubTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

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

        User attendant = currentUser();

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

        Produ product = null;
        String description = dto.descricao();
        BigDecimal unitPrice = dto.valorUnitario();

        if (dto.tipo() == OrderServiceItemType.PRODUTO) {

            if (dto.codigoProduto() == null ||
                    dto.codigoProduto().isBlank()) {
                throw new OrderBusinessException(
                        "Produto cadastrado é obrigatório para itens do tipo PRODUTO."
                );
            }

            product = produRepository.findById(dto.codigoProduto())
                    .orElseThrow(ProduNotFoundException::new);

            if (product.getValorDeVenda() == null) {
                throw new OrderBusinessException(
                        "Produto não possui preço de venda cadastrado."
                );
            }

            description = product.getNome();
            unitPrice = product.getValorDeVenda();

        } else if (dto.codigoProduto() != null &&
                !dto.codigoProduto().isBlank()) {

            product = produRepository.findById(dto.codigoProduto())
                    .orElseThrow(ProduNotFoundException::new);
        }

        BigDecimal subtotal = unitPrice.multiply(
                BigDecimal.valueOf(dto.quantidade())
        );

        OrderServiceItem item = OrderServiceItem.builder()
                .orderService(order)
                .produ(product)
                .descricao(description)
                .tipo(dto.tipo())
                .quantidade(dto.quantidade())
                .valorUnitario(unitPrice)
                .subTotal(subtotal)
                .build();

        itemRepository.save(item);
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

        if (itemRepository.findByOrderServiceOrderId(orderId).isEmpty()) {
            throw new OrderBusinessException(
                    "A OS precisa possuir pelo menos um item."
            );
        }

        BigDecimal total = response(order).valorTotal();

        if (total.compareTo(LIMITE_ORCAMENTO) > 0) {
            order.setOrderStatus(
                    OrderStatus.AGUARDANDO_ORCAMENTO
            );
        } else {
            order.setOrderStatus(
                    OrderStatus.AGUARDANDO_ORCAMENTO
            );
        }

        return response(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderServiceResponseDTO approveFinancialBudget(Long orderId) {

        OrderService order = findOrder(orderId);

        requireStatus(
                order,
                OrderStatus.AGUARDANDO_ORCAMENTO
        );

        order.setOrderStatus(
                OrderStatus.AGUARDANDO_ORCAMENTO
        );

        return response(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderServiceResponseDTO clientDecision(
            Long orderId, boolean approved) {

        OrderService order = findOrder(orderId);

        requireStatus(
                order,
                OrderStatus.AGUARDANDO_ORCAMENTO
        );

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

        if (!order.getTecnicoResponsavel().getId().equals(user.getId())) {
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

        // Repetição da conclusão não cria novo registro.
        if (order.getOrderStatus() == OrderStatus.CONCLUIDO) {
            return completionRepository
                    .findByOrderServiceOrderId(orderId)
                    .orElseThrow(() -> new OrderBusinessException(
                            "OS concluída sem registro de conclusão."
                    ));
        }

        requireStatus(order, OrderStatus.EM_ANDAMENTO);

        User technician = currentUser();

        if (!order.getTecnicoResponsavel().getId()
                .equals(technician.getId())) {
            throw new OrderBusinessException(
                    "Somente o técnico responsável pode concluir esta OS."
            );
        }

        OrderServiceCompletion completion =
                OrderServiceCompletion.builder()
                        .orderService(order)
                        .technician(technician)
                        .observacao(dto.observacao())
                        .build();

        order.setOrderStatus(OrderStatus.CONCLUIDO);
        order.setDataConclusao(LocalDateTime.now());

        orderRepository.save(order);

        return completionRepository.save(completion);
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