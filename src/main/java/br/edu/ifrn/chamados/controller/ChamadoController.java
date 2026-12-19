package br.edu.ifrn.chamados.controller;

import br.edu.ifrn.chamados.dto.ChamadoRequest;
import br.edu.ifrn.chamados.dto.ChamadoResponse;
import br.edu.ifrn.chamados.dto.InteracaoRequest;
import br.edu.ifrn.chamados.dto.InteracaoResponse;
import br.edu.ifrn.chamados.enums.Prioridade;
import br.edu.ifrn.chamados.enums.Status;
import br.edu.ifrn.chamados.service.ChamadoService;
import br.edu.ifrn.chamados.security.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/chamados")
public class ChamadoController {

    private final ChamadoService chamadoService;

    public ChamadoController(ChamadoService chamadoService) {
        this.chamadoService = chamadoService;
    }

    @PostMapping
    public ResponseEntity<ChamadoResponse> create(@AuthenticationPrincipal UsuarioAutenticado ator,
            @Valid @RequestBody ChamadoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chamadoService.create(ator, request));
    }

    @GetMapping
    public ResponseEntity<Page<ChamadoResponse>> findAll(
            @AuthenticationPrincipal UsuarioAutenticado ator,
            @RequestParam(required = false) Status status,
            @RequestParam(required = false) Prioridade prioridade,
            @RequestParam(required = false) Long setorId,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) Long solicitanteId,
            @RequestParam(required = false) Long tecnicoId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim,
            Pageable pageable) {
        return ResponseEntity.ok(chamadoService.findAll(
                ator, status, prioridade, setorId, categoriaId, solicitanteId, tecnicoId,
                dataInicio, dataFim, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ChamadoResponse> findById(@PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado ator) {
        return ResponseEntity.ok(chamadoService.findByIdComInteracoes(id, ator));
    }

    @PatchMapping("/{id}/assumir")
    public ResponseEntity<ChamadoResponse> assumir(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado ator) {
        return ResponseEntity.ok(chamadoService.assumir(id, ator));
    }

    @PatchMapping("/{id}/resolver")
    public ResponseEntity<ChamadoResponse> resolver(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado ator,
            @Valid @RequestBody ResolverRequest request) {
        return ResponseEntity.ok(chamadoService.resolver(id, ator, request.solucao()));
    }

    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<ChamadoResponse> cancelar(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado ator) {
        return ResponseEntity.ok(chamadoService.cancelar(id, ator));
    }

    @PostMapping("/{id}/interacoes")
    public ResponseEntity<InteracaoResponse> registrarInteracao(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado ator,
            @Valid @RequestBody InteracaoRequest request) {
        InteracaoResponse interacao = chamadoService.registrarInteracao(id, ator, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(interacao);
    }

    public record ResolverRequest(@NotBlank @Size(max = 1000) String solucao) {
    }
}
