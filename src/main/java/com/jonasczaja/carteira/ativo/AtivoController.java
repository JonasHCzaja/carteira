package com.jonasczaja.carteira.ativo;

import com.jonasczaja.carteira.comum.OrdenacaoPermitida;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/ativos")
public class AtivoController {

    private final AtivoService service;

    public AtivoController(AtivoService service){
        this.service = service;
    }

    @GetMapping
    public PagedModel<AtivoResponse> listar(
            @OrdenacaoPermitida({"id", "ticker", "nome", "tipo", "moeda"})
            @PageableDefault(sort = "ticker") Pageable pageable){
        Page<AtivoResponse> pagina = service.listarTodos(pageable);

        return new PagedModel<>(pagina);
    }

    @PostMapping
    public ResponseEntity<AtivoResponse> criar (@Valid @RequestBody AtivoRequest request,
                                                UriComponentsBuilder uriBuilder){
        AtivoResponse salvo = service.criar(request);

        URI uri = uriBuilder
                .path("/ativos/{id}")
                .buildAndExpand(salvo.id())
                .toUri();
        return ResponseEntity.created(uri).body(salvo);
    }
}
