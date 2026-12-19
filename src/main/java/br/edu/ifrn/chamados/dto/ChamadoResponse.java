package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.enums.Prioridade;
import br.edu.ifrn.chamados.enums.Status;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;

public record ChamadoResponse(
        Long id,
        String titulo,
        String descricao,
        String local,
        Prioridade prioridade,
        Status status,
        LocalDateTime dataAbertura,
        LocalDateTime dataFechamento,
        String solucao,
        Long categoriaId,
        String categoriaNome,
        Long setorId,
        String setorNome,
        Long solicitanteId,
        String solicitanteNome,
        Long tecnicoId,
        String tecnicoNome,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<InteracaoResponse> interacoes) {
}
