package com.infinity.os.types;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum OrderServiceItemType {

    SERVICO, PRODUTO, MATERIAL;

    @JsonCreator
    public static OrderServiceItemType forValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Status não pode ser nulo.");
        }
        for (OrderServiceItemType s : OrderServiceItemType.values()) {
            if (s.name().equalsIgnoreCase(value)) {
                return s;
            }
        }
        throw new IllegalArgumentException(
                "Status inválido: '" + value + "'. Valores aceitos: SERVICO, PRODUTO OU MATERIAL."
        );
    }
}
