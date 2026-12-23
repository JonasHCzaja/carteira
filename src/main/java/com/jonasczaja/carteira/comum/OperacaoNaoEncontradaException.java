package com.jonasczaja.carteira.comum;

public class OperacaoNaoEncontradaException extends RuntimeException {
    public OperacaoNaoEncontradaException(String message) {
        super(message);
    }
}
