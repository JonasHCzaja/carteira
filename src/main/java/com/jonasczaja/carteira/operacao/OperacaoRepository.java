package com.jonasczaja.carteira.operacao;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OperacaoRepository extends JpaRepository<Operacao, Long> {

    @EntityGraph(attributePaths = "ativo")
    Page<Operacao> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "ativo")
    Page<Operacao> findByAtivoTicker(String ticker, Pageable pageable);
}
