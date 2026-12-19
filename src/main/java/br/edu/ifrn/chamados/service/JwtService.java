package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.config.JwtConfig;
import br.edu.ifrn.chamados.dto.LoginResponse;
import br.edu.ifrn.chamados.model.Usuario;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final long expiraEmSegundos;

    public JwtService(JwtEncoder jwtEncoder,
                      @Value("${APP_JWT_EXPIRATION_SECONDS:1800}") long expiraEmSegundos) {
        if (expiraEmSegundos <= 0) {
            throw new IllegalArgumentException("APP_JWT_EXPIRATION_SECONDS deve ser positivo.");
        }
        this.jwtEncoder = jwtEncoder;
        this.expiraEmSegundos = expiraEmSegundos;
    }

    public LoginResponse emitir(Usuario usuario) {
        Instant agora = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.EMISSOR)
                .subject(usuario.getEmail())
                .issuedAt(agora)
                .expiresAt(agora.plusSeconds(expiraEmSegundos))
                .claim("perfil", usuario.getTipo().name())
                .claim("uid", usuario.getId().toString())
                .build();

        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(cabecalho, claims))
                .getTokenValue();

        return new LoginResponse(token, "Bearer", expiraEmSegundos);
    }
}
