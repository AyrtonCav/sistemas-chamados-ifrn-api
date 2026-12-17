package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.enums.Prioridade;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChamadoRequest(
        @NotBlank @Size(max = 255) String titulo,
        @NotBlank @Size(max = 1000) String descricao,
        @NotBlank @Size(max = 255) String local,
        Prioridade prioridade,
        @NotNull @Valid ReferenciaRequest categoria,
        @NotNull @Valid ReferenciaRequest solicitante) {
}
