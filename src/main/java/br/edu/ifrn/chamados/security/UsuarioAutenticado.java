package br.edu.ifrn.chamados.security;

import br.edu.ifrn.chamados.enums.TipoUsuario;

import java.security.Principal;

public record UsuarioAutenticado(Long id, String email, TipoUsuario tipo, Long setorId) implements Principal {

    @Override
    public String getName() {
        return email;
    }
}
