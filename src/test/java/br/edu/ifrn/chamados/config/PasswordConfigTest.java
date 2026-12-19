package br.edu.ifrn.chamados.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordConfigTest {

    @Test
    void confereSenhaCorretaERejeitaSenhaIncorreta() {
        PasswordEncoder encoder = new PasswordConfig().passwordEncoder();
        String hash = encoder.encode("senha-ficticia");

        assertTrue(encoder.matches("senha-ficticia", hash));
        assertFalse(encoder.matches("outra-senha", hash));
    }
}