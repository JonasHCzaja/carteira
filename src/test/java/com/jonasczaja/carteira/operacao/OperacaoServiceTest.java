package com.jonasczaja.carteira.operacao;

import com.jonasczaja.carteira.ativo.*;
import com.jonasczaja.carteira.comum.AtivoNaoEncontradoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OperacaoServiceTest {

    @Mock
    OperacaoRepository operacaoRepository;

    @Mock
    AtivoService ativoService;

    @InjectMocks
    OperacaoService operacaoService;


    @Test
    void deveSalvarOperacaoValida(){
        Ativo ativo = umAtivo("QQQQ4");

        when(ativoService.buscarEntidadePorTicker("QQQQ4")).thenReturn(ativo);
        when(operacaoRepository.save(any(Operacao.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OperacaoRequest request = new OperacaoRequest("QQQQ4", TipoOperacao.COMPRA, new BigDecimal("100.0"), new BigDecimal("20.0"), LocalDateTime.of(2026, 12, 6, 16, 45));
        OperacaoResponse registrada = operacaoService.registrar(request);

        assertThat(registrada.ativoTicker()).isEqualTo("QQQQ4");
        assertThat(registrada.tipo()).isEqualTo(TipoOperacao.COMPRA);
        assertThat(registrada.quantidade()).isEqualByComparingTo("100");
        assertThat(registrada.precoUnitario()).isEqualByComparingTo("20");
        assertThat(registrada.data()).isEqualTo(LocalDateTime.of(2026, 12, 6, 16, 45));
    }

    @Test
    void deveRecusarTickerInexistente(){
        when(ativoService.buscarEntidadePorTicker("ZZZZ4")).thenThrow(new AtivoNaoEncontradoException("Não foi possível encontrar o ativo com o ticker ZZZZ4"));

        OperacaoRequest request = new OperacaoRequest("ZZZZ4", TipoOperacao.COMPRA, new BigDecimal("100.0"), new BigDecimal("20.0"), LocalDateTime.of(2026, 12, 6, 16, 45));

        assertThatThrownBy(() ->
                operacaoService.registrar(request))
                .isInstanceOf(AtivoNaoEncontradoException.class)
                .hasMessageContaining("Não foi possível encontrar");

        verify(operacaoRepository, never()).save(any());
    }

    private Ativo umAtivo(String ticker){
        return new Ativo(ticker, "Qualquer", TipoAtivo.ACAO, Moeda.BRL,
                new PessoaJuridica("Emissor", "00000000000000"));
    }
}
