package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.enums.TipoUsuario;

public record UsuarioResponse(
        Long id, String nome, String email, Integer matricula, TipoUsuario tipo, Long setorId, String setorNome, boolean ativo) {
}
