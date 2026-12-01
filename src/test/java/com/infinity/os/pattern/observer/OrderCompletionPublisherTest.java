package com.infinity.os.pattern.observer;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderCompletionPublisherTest {

    private final OrderCompletedEvent evento =
            new OrderCompletedEvent(1L, 2L, 3L, "obs", LocalDateTime.now());

    @Test
    void notificaTodosOsObserversRegistrados() {
        List<OrderCompletedEvent> a = new ArrayList<>();
        List<OrderCompletedEvent> b = new ArrayList<>();
        OrderCompletionPublisher publisher = new OrderCompletionPublisher(List.of(a::add));
        publisher.attach(b::add);

        publisher.notifyObservers(evento);

        assertEquals(1, a.size());
        assertEquals(1, b.size());
    }

    @Test
    void observerRemovidoNaoRecebeMaisEventos() {
        List<OrderCompletedEvent> recebidos = new ArrayList<>();
        OrderCompletionObserver obs = recebidos::add;
        OrderCompletionPublisher publisher = new OrderCompletionPublisher(new ArrayList<>());
        publisher.attach(obs);
        publisher.detach(obs);

        publisher.notifyObservers(evento);

        assertTrue(recebidos.isEmpty());
    }

    @Test
    void falhaEmUmObserverNaoImpedeOsDemais() {
        List<OrderCompletedEvent> recebidos = new ArrayList<>();
        OrderCompletionObserver quebrado = e -> { throw new IllegalStateException("falha"); };
        OrderCompletionPublisher publisher =
                new OrderCompletionPublisher(List.of(quebrado, recebidos::add));

        publisher.notifyObservers(evento);

        assertEquals(1, recebidos.size());
    }
}