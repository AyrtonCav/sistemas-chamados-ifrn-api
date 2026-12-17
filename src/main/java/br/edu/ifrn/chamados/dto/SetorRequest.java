package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SetorRequest(
        @NotBlank @Size(max = 255) String nome,
        @NotBlank @Size(max = 255) String sigla) {
}
