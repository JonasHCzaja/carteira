package com.jonasczaja.carteira.operacao;

import com.jonasczaja.carteira.ativo.Ativo;
import com.jonasczaja.carteira.ativo.AtivoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OperacaoService {

    private final OperacaoRepository operacaoRepository;
    private final AtivoService ativoService;

    public OperacaoService(OperacaoRepository operacaoRepository, AtivoService ativoService) {
        this.operacaoRepository = operacaoRepository;
        this.ativoService = ativoService;
    }

    @Transactional
    public OperacaoResponse registrar(OperacaoRequest request){
        Ativo ativo = ativoService.buscarEntidadePorTicker(request.ticker());
        Operacao operacao = request.toEntity(ativo);
        return OperacaoResponse.from(operacaoRepository.save(operacao));
    }

    @Transactional(readOnly = true)
    public Page<OperacaoResponse> listar(Pageable pageable){
        return operacaoRepository.findAll(pageable).map(OperacaoResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<OperacaoResponse> listarPorTicker(String ticker, Pageable pageable){
        return operacaoRepository.findByAtivoTicker(ticker, pageable).map(OperacaoResponse::from);
    }
}
