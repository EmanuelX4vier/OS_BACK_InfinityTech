package com.infinity.os.pattern.facade;

import com.infinity.os.entity.OrderService;
import com.infinity.os.entity.OrderServiceCompletion;
import com.infinity.os.entity.User;
import com.infinity.os.exception.OrderBusinessException;
import com.infinity.os.pattern.observer.OrderCompletedEvent;
import com.infinity.os.pattern.observer.OrderCompletionSubject;
import com.infinity.os.repository.OrderServiceCompletionRepository;
import com.infinity.os.repository.OrderServiceRepository;
import com.infinity.os.types.OrderStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Padrão GoF Facade (estrutural): fachada única para o fechamento completo da OS.
 * Valida a transição, confere o técnico, registra a conclusão, atualiza o status,
 * persiste e notifica os observers somente na primeira conclusão (idempotente).
 */
@Component
public class OrderClosingFacade {

    private final OrderServiceRepository orderRepository;
    private final OrderServiceCompletionRepository completionRepository;
    private final OrderCompletionSubject completionSubject;

    public OrderClosingFacade(OrderServiceRepository orderRepository,
                              OrderServiceCompletionRepository completionRepository,
                              OrderCompletionSubject completionSubject) {
        this.orderRepository = orderRepository;
        this.completionRepository = completionRepository;
        this.completionSubject = completionSubject;
    }

    public OrderServiceCompletion fechar(OrderService order, User technician, String observacao) {

        // Repetição da conclusão: devolve o registro existente, sem novo save e sem notificação.
        if (order.getOrderStatus() == OrderStatus.CONCLUIDO) {
            return completionRepository
                    .findByOrderServiceOrderId(order.getOrderId())
                    .orElseThrow(() -> new OrderBusinessException(
                            "OS concluída sem registro de conclusão."
                    ));
        }

        if (order.getOrderStatus() != OrderStatus.EM_ANDAMENTO) {
            throw new OrderBusinessException("Operação inválida para o status atual da OS.");
        }

        if (order.getTecnicoResponsavel() == null
                || !order.getTecnicoResponsavel().getId().equals(technician.getId())) {
            throw new OrderBusinessException("Somente o técnico responsável pode concluir esta OS.");
        }

        OrderServiceCompletion completion = OrderServiceCompletion.builder()
                .orderService(order)
                .technician(technician)
                .observacao(observacao)
                .build();

        order.setOrderStatus(OrderStatus.CONCLUIDO);
        order.setDataConclusao(LocalDateTime.now());

        orderRepository.save(order);
        OrderServiceCompletion saved = completionRepository.save(completion);

        completionSubject.notifyObservers(new OrderCompletedEvent(
                order.getOrderId(),
                order.getClient() != null ? order.getClient().getId() : null,
                technician.getId(),
                observacao,
                order.getDataConclusao()
        ));

        return saved;
    }
}