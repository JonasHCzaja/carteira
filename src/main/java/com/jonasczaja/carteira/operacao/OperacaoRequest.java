package com.jonasczaja.carteira.operacao;

import com.jonasczaja.carteira.ativo.Ativo;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OperacaoRequest(

        @NotBlank(message = "O ativo é obrigatório")
        @Size(max = 10, message = "O ticker deve possuir no máximo 10 caracteres")
        String ticker,

        @NotNull(message = "O tipo da operação é obrigatório")
        TipoOperacao tipo,

        @NotNull(message = "A quantidade é obrigatória")
        @Positive(message = "A quantidade deve ser maior que zero")
        BigDecimal quantidade,

        @NotNull(message = "O preço unitário é obrigatória")
        @Positive(message = "O preço unitário deve ser maior que zero")
        BigDecimal precoUnitario,

        @NotNull(message = "A data é obrigatória")
        @PastOrPresent(message = "A data da operação não pode ser futura")
        LocalDateTime data

) {
        public Operacao toEntity(Ativo ativo){
                return new Operacao(ativo, tipo, quantidade, precoUnitario, data);
        }

}
