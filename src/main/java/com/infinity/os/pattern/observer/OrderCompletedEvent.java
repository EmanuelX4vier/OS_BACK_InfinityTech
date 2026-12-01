package com.infinity.os.pattern.observer;

import java.time.LocalDateTime;

public record OrderCompletedEvent(
        Long orderId,
        Long clientId,
        Long technicianId,
        String observacao,
        LocalDateTime concluidaEm
) {}