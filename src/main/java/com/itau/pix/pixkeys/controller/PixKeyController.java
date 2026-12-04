package com.itau.pix.pixkeys.controller;

import com.itau.pix.auth.AcessoAtual;
import com.itau.pix.pixkeys.dto.CreatePixKeyRequest;
import com.itau.pix.pixkeys.dto.InactivatedPixKeyResponse;
import com.itau.pix.pixkeys.dto.PixKeyCreatedResponse;
import com.itau.pix.pixkeys.dto.PixKeyResponse;
import com.itau.pix.pixkeys.dto.PixKeySearchResponse;
import com.itau.pix.pixkeys.dto.UpdatePixKeyRequest;
import com.itau.pix.pixkeys.service.PixKeyService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/pix-keys")
@Tag(name = "Chaves PIX")
public class PixKeyController {

    private final PixKeyService service;
    private final AcessoAtual acessoAtual;

    public PixKeyController(PixKeyService service, AcessoAtual acessoAtual) {
        this.service = service;
        this.acessoAtual = acessoAtual;
    }

    /** O case pede explicitamente HTTP 200 na inclusao (nao 201). */
    @PostMapping
    public PixKeyCreatedResponse incluir(@Valid @RequestBody CreatePixKeyRequest request) {
        return PixKeyCreatedResponse.of(service.incluir(request, acessoAtual.resolver()));
    }

    @PutMapping("/{id}")
    public PixKeyResponse alterar(@PathVariable UUID id, @Valid @RequestBody UpdatePixKeyRequest request) {
        return service.alterar(id, request, acessoAtual.resolver());
    }

    @DeleteMapping("/{id}")
    public InactivatedPixKeyResponse inativar(@PathVariable UUID id) {
        return service.inativar(id, acessoAtual.resolver());
    }

    @GetMapping("/{id}")
    public PixKeySearchResponse consultarPorId(@PathVariable UUID id) {
        return service.consultarPorId(id, acessoAtual.resolver());
    }

    @GetMapping
    public List<PixKeySearchResponse> consultar(@RequestParam(required = false) String id,
                                                @RequestParam(required = false) String numeroAgencia,
                                                @RequestParam(required = false) String numeroConta,
                                                @RequestParam(required = false) String tipoChave) {
        return service.consultar(id, numeroAgencia, numeroConta, tipoChave, acessoAtual.resolver());
    }
}
