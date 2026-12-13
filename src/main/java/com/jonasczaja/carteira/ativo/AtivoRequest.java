package com.jonasczaja.carteira.ativo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AtivoRequest(

        @NotBlank(message = "O ticker é obrigatório")
        @Size(max = 10, message = "O ticker deve possuir no máximo 10 caracteres")
        String ticker,

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 100, message = "O nome deve possuir no máximo 100 caracteres")
        String nome,

        @NotNull(message = "O tipo é obrigatório")
        TipoAtivo tipo,

        @NotNull(message = "A moeda é obrigatória")
        Moeda moeda,

        @NotBlank(message = "O nome do emissor é obrigatório")
        String emissorNome,

        @Pattern(
                regexp = "^[0-9A-Z]{12}[0-9]{2}$",
                message = "O CNPJ deve ter 14 caracteres, sem pontuação"
        )
        String emissorCnpj

) {
    public Ativo toEntity(PessoaJuridica emissor) {
        return new Ativo(ticker, nome, tipo, moeda, emissor);
    }
}
