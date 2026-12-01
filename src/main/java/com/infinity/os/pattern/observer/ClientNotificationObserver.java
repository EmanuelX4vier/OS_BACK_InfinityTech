package com.infinity.os.pattern.observer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Observer concreto: simula a notificação ao cliente (aqui, apenas log). */
@Component
public class ClientNotificationObserver implements OrderCompletionObserver {

    private static final Logger log = LoggerFactory.getLogger(ClientNotificationObserver.class);

    @Override
    public void onOrderCompleted(OrderCompletedEvent event) {
        log.info("Notificação: OS {} do cliente {} concluída pelo técnico {} em {}.",
                event.orderId(), event.clientId(), event.technicianId(), event.concluidaEm());
    }
}