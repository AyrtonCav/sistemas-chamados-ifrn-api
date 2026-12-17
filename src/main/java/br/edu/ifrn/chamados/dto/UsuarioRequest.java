package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.enums.TipoUsuario;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioRequest(
        @NotBlank(message = "O nome é obrigatório") @Size(max = 255) String nome,
        @NotBlank(message = "O e-mail é obrigatório") @Email(message = "Formato de e-mail inválido")
        @Size(max = 255) String email,
        @NotNull(message = "A matrícula é obrigatória") Integer matricula,
        @NotNull(message = "O tipo de usuário é obrigatório") TipoUsuario tipo,
        @Valid ReferenciaRequest setor) {
}
