package com.jonasczaja.carteira.ativo;

public record AtivoResponse(Long id, String ticker, String nome, TipoAtivo tipo, Moeda moeda, String emissorNome, String emissorCnpj) {

    public static AtivoResponse from(Ativo ativo){
        return new AtivoResponse(ativo.getId(), ativo.getTicker(), ativo.getNome(), ativo.getTipo(), ativo.getMoeda(), ativo.getEmissor().getNome(), ativo.getEmissor().getCnpj());
    }
}
