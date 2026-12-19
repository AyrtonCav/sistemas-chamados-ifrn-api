package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SetorPatchRequest(
        @Size(max = 255) @Pattern(regexp = "(?s).*\\S.*") String nome,
        @Size(max = 255) @Pattern(regexp = "(?s).*\\S.*") String sigla) {
}
