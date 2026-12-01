package com.infinity.os.pattern.observer;

public interface OrderCompletionSubject {

    void attach(OrderCompletionObserver observer);

    void detach(OrderCompletionObserver observer);

    void notifyObservers(OrderCompletedEvent event);
}