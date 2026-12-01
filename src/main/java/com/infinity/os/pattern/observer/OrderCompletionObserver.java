package com.infinity.os.pattern.observer;

public interface OrderCompletionObserver {

    void onOrderCompleted(OrderCompletedEvent event);
}