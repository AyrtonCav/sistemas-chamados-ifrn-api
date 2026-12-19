package br.edu.ifrn.chamados.controller;

import br.edu.ifrn.chamados.dto.CategoriaResponse;
import br.edu.ifrn.chamados.dto.SetorPatchRequest;
import br.edu.ifrn.chamados.dto.SetorRequest;
import br.edu.ifrn.chamados.dto.SetorResponse;
import br.edu.ifrn.chamados.service.CategoriaService;
import br.edu.ifrn.chamados.service.SetorService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/setores")
public class SetorController {

    private final SetorService setorService;
    private final CategoriaService categoriaService;

    public SetorController(SetorService setorService, CategoriaService categoriaService) {
        this.setorService = setorService;
        this.categoriaService = categoriaService;
    }

    @PostMapping
    public ResponseEntity<SetorResponse> create(@Valid @RequestBody SetorRequest request) {
        SetorResponse setorCriado = setorService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(setorCriado);
    }

    @GetMapping
    public ResponseEntity<Page<SetorResponse>> findAll(
            @RequestParam(name = "nome", required = false) String nome,
            Pageable pageable) {
        return ResponseEntity.ok(setorService.findAll(nome, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SetorResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(setorService.getById(id));
    }

    @GetMapping("/{id}/categorias")
    public ResponseEntity<Page<CategoriaResponse>> findCategorias(
            @PathVariable Long id,
            Pageable pageable) {
        return ResponseEntity.ok(categoriaService.findBySetorId(id, pageable));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SetorResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody SetorRequest request) {
        return ResponseEntity.ok(setorService.update(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<SetorResponse> patch(
            @PathVariable Long id,
            @Valid @RequestBody SetorPatchRequest request) {
        return ResponseEntity.ok(setorService.patch(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        setorService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
