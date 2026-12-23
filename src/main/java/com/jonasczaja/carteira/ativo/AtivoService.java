package com.jonasczaja.carteira.ativo;

import com.jonasczaja.carteira.comum.AtivoNaoEncontradoException;
import com.jonasczaja.carteira.comum.RegraDeNegocioException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AtivoService {

    private final AtivoRepository ativoRepository;
    private final PessoaJuridicaRepository emissorRepository;

    public AtivoService(AtivoRepository ativoRepository,
                        PessoaJuridicaRepository emissorRepository){
        this.ativoRepository = ativoRepository;
        this.emissorRepository = emissorRepository;
    }

    @Transactional
    public AtivoResponse criar(AtivoRequest request){
        if (ativoRepository.existsByTicker(request.ticker())) {
            throw new RegraDeNegocioException("Já existe ativo com o ticker " + request.ticker());
        }

        PessoaJuridica emissor = resolverEmissor(request);

        Ativo ativo = request.toEntity(emissor);

        return AtivoResponse.from(ativoRepository.save(ativo));
    }

    @Transactional(readOnly = true)
    public Page<AtivoResponse> listarTodos(Pageable pageable){
        return ativoRepository.findAll(pageable).map(AtivoResponse::from);
    }

    public Ativo buscarEntidadePorTicker(String ticker){
        return ativoRepository.findByTicker(ticker)
                .orElseThrow(() -> new AtivoNaoEncontradoException(
                        "Não foi possível encontrar o ativo com o ticker " + ticker));

    }

    private PessoaJuridica resolverEmissor(AtivoRequest request){
        if (request.emissorCnpj() != null) {
            return emissorRepository.findByCnpj(request.emissorCnpj())
                    .orElseGet(() -> emissorRepository.save(
                            new PessoaJuridica(request.emissorNome(), request.emissorCnpj())));
        }
        return emissorRepository.findByNome(request.emissorNome())
                .orElseGet(() -> emissorRepository.save(
                        new PessoaJuridica(request.emissorNome(), null)));
    }

}
