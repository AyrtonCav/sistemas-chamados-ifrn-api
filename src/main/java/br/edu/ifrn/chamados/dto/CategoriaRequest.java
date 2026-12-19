package br.edu.ifrn.chamados.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CategoriaRequest(
        @NotBlank @Size(max = 255) String nome,
        @NotBlank @Size(max = 255) String descricao,
        @NotNull @Valid ReferenciaRequest setor) {
}
