package com.jonasczaja.carteira.ativo;

import jakarta.persistence.*;

@Entity
@Table(uniqueConstraints =
        @UniqueConstraint(name = "uk_ativo_ticker", columnNames = "ticker"))
public class Ativo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 10)
    private String ticker;

    @Column(nullable = false, length = 100)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoAtivo tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Moeda moeda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "emissor_id", nullable = false)
    private PessoaJuridica emissor;

    public Ativo() {
    }

    public Ativo(String ticker, String nome, TipoAtivo tipo, Moeda moeda, PessoaJuridica emissor) {
        this.ticker = ticker;
        this.nome = nome;
        this.tipo = tipo;
        this.moeda = moeda;
        this.emissor = emissor;
    }

    public Long getId() {
        return id;
    }

    void setId(Long id) {
        this.id = id;
    }

    public String getTicker() {
        return ticker;
    }

    public void setTicker(String ticker) {
        this.ticker = ticker;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public TipoAtivo getTipo() {
        return tipo;
    }

    public void setTipo(TipoAtivo tipo) {
        this.tipo = tipo;
    }

    public Moeda getMoeda() {
        return moeda;
    }

    public void setMoeda(Moeda moeda) {
        this.moeda = moeda;
    }

    public PessoaJuridica getEmissor() {
        return emissor;
    }

    public void setEmissor(PessoaJuridica emissor) {
        this.emissor = emissor;
    }
}
