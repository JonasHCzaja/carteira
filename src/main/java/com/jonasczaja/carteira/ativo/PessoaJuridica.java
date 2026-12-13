package com.jonasczaja.carteira.ativo;

import jakarta.persistence.*;

@Entity
@Table(name = "pessoa_juridica",
        uniqueConstraints = @UniqueConstraint(name = "uk_pessoa_juridica_cnpj", columnNames = "cnpj"))
public class PessoaJuridica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(length = 14)
    private String cnpj;

    public PessoaJuridica() {
    }

    public PessoaJuridica(String nome, String cnpj) {
        this.nome = nome;
        this.cnpj = cnpj;
    }

    public Long getId() {
        return id;
    }

    void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCnpj() {
        return cnpj;
    }

    public void setCnpj(String cnpj) {
        this.cnpj = cnpj;
    }
}
