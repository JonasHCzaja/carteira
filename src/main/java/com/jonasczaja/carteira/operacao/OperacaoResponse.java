package com.jonasczaja.carteira.operacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OperacaoResponse(Long id, String ativoTicker, String ativoNome, TipoOperacao tipo, BigDecimal quantidade, BigDecimal precoUnitario, LocalDateTime data) {

    public static OperacaoResponse from(Operacao operacao){
        return new OperacaoResponse(operacao.getId(), operacao.getAtivo().getTicker(), operacao.getAtivo().getNome(), operacao.getTipo(), operacao.getQuantidade(), operacao.getPrecoUnitario(), operacao.getData());
    }
}
