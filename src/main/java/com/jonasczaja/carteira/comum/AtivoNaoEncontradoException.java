package com.jonasczaja.carteira.comum;

public class AtivoNaoEncontradoException extends RuntimeException {
    public AtivoNaoEncontradoException(String message) {
        super(message);
    }
}
