package com.infinity.os.pattern.facade;

import com.infinity.os.entity.Client;
import com.infinity.os.entity.OrderService;
import com.infinity.os.entity.OrderServiceCompletion;
import com.infinity.os.entity.User;
import com.infinity.os.exception.OrderBusinessException;
import com.infinity.os.pattern.observer.OrderCompletedEvent;
import com.infinity.os.pattern.observer.OrderCompletionPublisher;
import com.infinity.os.repository.OrderServiceCompletionRepository;
import com.infinity.os.repository.OrderServiceRepository;
import com.infinity.os.types.Functions;
import com.infinity.os.types.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderClosingFacadeTest {

    @Mock private OrderServiceRepository orderRepository;
    @Mock private OrderServiceCompletionRepository completionRepository;

    private final List<OrderCompletedEvent> eventos = new ArrayList<>();
    private OrderClosingFacade facade;
    private User tecnico;

    @BeforeEach
    void setUp() {
        OrderCompletionPublisher publisher = new OrderCompletionPublisher(new ArrayList<>());
        publisher.attach(eventos::add);
        facade = new OrderClosingFacade(orderRepository, completionRepository, publisher);

        tecnico = User.builder().id(5L).nome("Téc").email("t@x.com").senha("s").funcao(Functions.TEC).build();

        when(completionRepository.save(any(OrderServiceCompletion.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private OrderService os(OrderStatus status, User tec) {
        return OrderService.builder().orderId(1L).orderStatus(status).tecnicoResponsavel(tec)
                .client(Client.builder().id(9L).build()).build();
    }

    @Test
    void fechar_primeiraVez_concluiPersisteENotificaUmaVez() {
        OrderService os = os(OrderStatus.EM_ANDAMENTO, tecnico);

        OrderServiceCompletion c = facade.fechar(os, tecnico, "ok");

        assertEquals(OrderStatus.CONCLUIDO, os.getOrderStatus());
        assertNotNull(os.getDataConclusao());
        assertEquals("ok", c.getObservacao());
        verify(orderRepository).save(os);
        assertEquals(1, eventos.size());
        assertEquals(9L, eventos.get(0).clientId());
    }

    @Test
    void fechar_segundaVez_devolveRegistroExistenteSemNotificar() {
        OrderService os = os(OrderStatus.EM_ANDAMENTO, tecnico);
        OrderServiceCompletion primeira = facade.fechar(os, tecnico, "ok");
        when(completionRepository.findByOrderServiceOrderId(1L)).thenReturn(Optional.of(primeira));

        OrderServiceCompletion segunda = facade.fechar(os, tecnico, "ok");

        assertSame(primeira, segunda);
        assertEquals(1, eventos.size());
        verify(completionRepository, times(1)).save(any(OrderServiceCompletion.class));
    }

    @Test
    void fechar_osConcluidaSemRegistro_lancaRegraDeNegocio() {
        OrderService os = os(OrderStatus.CONCLUIDO, tecnico);
        when(completionRepository.findByOrderServiceOrderId(1L)).thenReturn(Optional.empty());

        assertThrows(OrderBusinessException.class, () -> facade.fechar(os, tecnico, "ok"));
    }

    @Test
    void fechar_foraDeEmAndamento_transicaoProibida() {
        OrderService os = os(OrderStatus.APROVADO, tecnico);

        assertThrows(OrderBusinessException.class, () -> facade.fechar(os, tecnico, "ok"));

        assertEquals(OrderStatus.APROVADO, os.getOrderStatus());
        assertTrue(eventos.isEmpty());
    }

    @Test
    void fechar_porOutroTecnico_negado() {
        User outro = User.builder().id(6L).funcao(Functions.TEC).build();
        OrderService os = os(OrderStatus.EM_ANDAMENTO, tecnico);

        assertThrows(OrderBusinessException.class, () -> facade.fechar(os, outro, "ok"));

        assertTrue(eventos.isEmpty());
    }
}