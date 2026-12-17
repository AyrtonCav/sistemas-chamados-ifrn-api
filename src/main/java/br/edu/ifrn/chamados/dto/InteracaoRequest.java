package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record InteracaoRequest(@NotNull @Positive Long autorId, @NotBlank @Size(max = 1000) String texto) {
}
