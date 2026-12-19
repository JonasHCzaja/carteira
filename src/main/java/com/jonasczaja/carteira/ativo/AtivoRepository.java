package com.jonasczaja.carteira.ativo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AtivoRepository extends JpaRepository<Ativo, Long> {

    Optional<Ativo> findByTicker(String ticker);

    boolean existsByTicker(String ticker);

    @EntityGraph(attributePaths = "emissor")
    Page<Ativo> findAll(Pageable pageable);
}
