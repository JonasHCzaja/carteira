package com.jonasczaja.carteira.ativo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PessoaJuridicaRepository extends JpaRepository<PessoaJuridica, Long> {

    Optional<PessoaJuridica> findByCnpj(String cnpj);

    Optional<PessoaJuridica> findByNome(String nome);
}
