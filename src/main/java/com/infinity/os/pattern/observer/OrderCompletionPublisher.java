package com.infinity.os.pattern.observer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A falha de um observer é registrada em log e não desfaz a conclusão da OS nem
 * impede os demais observers.
 */

@Component
public class OrderCompletionPublisher implements OrderCompletionSubject {

    private static final Logger log = LoggerFactory.getLogger(OrderCompletionPublisher.class);

    private final List<OrderCompletionObserver> observers = new CopyOnWriteArrayList<>();

    public OrderCompletionPublisher(List<OrderCompletionObserver> initialObservers) {
        this.observers.addAll(initialObservers);
    }

    @Override
    public void attach(OrderCompletionObserver observer) {
        observers.add(observer);
    }

    @Override
    public void detach(OrderCompletionObserver observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(OrderCompletedEvent event) {
        for (OrderCompletionObserver observer : observers) {
            try {
                observer.onOrderCompleted(event);
            } catch (RuntimeException ex) {
                log.error("Falha ao notificar observer {} sobre a OS {}",
                        observer.getClass().getSimpleName(), event.orderId(), ex);
            }
        }
    }
}