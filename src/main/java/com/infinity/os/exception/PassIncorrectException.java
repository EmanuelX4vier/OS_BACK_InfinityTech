package com.infinity.os.exception;

public class PassIncorrectException extends RuntimeException {
    public PassIncorrectException() {
        super("Senha incorreta, verifique novamente.");
    }
}
