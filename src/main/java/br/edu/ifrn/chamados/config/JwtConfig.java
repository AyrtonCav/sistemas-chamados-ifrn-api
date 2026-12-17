package br.edu.ifrn.chamados.config;

import java.util.Base64;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration
public class JwtConfig {

    @Bean
    public JwtEncoder jwtEncoder(@Value("${APP_JWT_SECRET}") String segredoBase64) {
        byte[] chave = Base64.getDecoder().decode(segredoBase64);
        if (chave.length < 32) {
            throw new IllegalArgumentException("APP_JWT_SECRET deve ter pelo menos 32 bytes.");
        }

        var chaveSecreta = new SecretKeySpec(chave, "HmacSHA256");

        return NimbusJwtEncoder.withSecretKey(chaveSecreta)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }
}