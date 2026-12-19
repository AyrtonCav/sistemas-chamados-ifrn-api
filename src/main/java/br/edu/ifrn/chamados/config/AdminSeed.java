package br.edu.ifrn.chamados.config;

import br.edu.ifrn.chamados.enums.TipoUsuario;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;

@Configuration
public class AdminSeed {

    @Bean
    ApplicationRunner cadastrarAdmin(UsuarioRepository usuarios, PasswordEncoder encoder,
            @Value("${APP_ADMIN_EMAIL:admin@chamados.local}") String email,
            @Value("${APP_ADMIN_PASSWORD:}") String senha,
            @Value("${APP_ADMIN_MATRICULA:999999999}") int matricula) {
        return args -> {
            if (senha.isEmpty()) {
                return;
            }

            if (usuarios.findByEmail(email).isEmpty()) {
                if (senha.isBlank() || senha.length() < 8 || senha.getBytes(StandardCharsets.UTF_8).length > 72) {
                    throw new IllegalArgumentException("A senha inicial do ADMIN deve ter de 8 caracteres a 72 bytes.");
                }
                usuarios.inserirAdmin(email, matricula, encoder.encode(senha));
            }

            if (usuarios.findByEmail(email).filter(usuario -> usuario.getTipo() == TipoUsuario.ADMIN
                    && usuario.isEnabled() && usuario.getSenhaHash() != null).isEmpty()) {
                throw new IllegalStateException("O e-mail inicial do ADMIN já pertence a uma conta incompatível.");
            }
        };
    }
}
