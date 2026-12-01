package com.infinity.os.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Perfil do usuário não autorizado para a operação da OS.
 * Estende OrderBusinessException, mas responde 403 em vez de 400.
 */
@ResponseStatus(HttpStatus.FORBIDDEN)
public class OrderAccessDeniedException extends OrderBusinessException {

    public OrderAccessDeniedException(String message) {
        super(message);
    }
}