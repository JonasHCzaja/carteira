package com.jonasczaja.carteira.operacao;

import com.jonasczaja.carteira.comum.OrdenacaoPermitida;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

import static org.springframework.data.domain.Sort.Direction.DESC;

@RestController
@RequestMapping("/operacoes")
public class OperacaoController {

    private final OperacaoService service;

    public OperacaoController(OperacaoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<OperacaoResponse> registrar(@Valid @RequestBody OperacaoRequest request,
                                                  UriComponentsBuilder uriBuilder){
        OperacaoResponse salva = service.registrar(request);

        URI uri = uriBuilder
                .path("/operacoes/{id}")
                .buildAndExpand(salva.id())
                .toUri();
        return ResponseEntity.created(uri).body(salva);
    }

    @GetMapping
    public PagedModel<OperacaoResponse> listar(
            @RequestParam(required = false)
            @Size(min = 1, max = 10, message = "O ticker deve ter entre 1 e 10 caracteres")
            String ticker,
            @OrdenacaoPermitida({"id", "data", "quantidade", "precoUnitario"})
            @PageableDefault(sort = "data", direction = DESC) Pageable pageable){

        Page<OperacaoResponse> pagina = (ticker == null)
                ? service.listar(pageable)
                : service.listarPorTicker(ticker, pageable);

        return new PagedModel<>(pagina);
    }



}
