package br.edu.ifrn.chamados.security;

import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

@Component
public class JwtUsuarioConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UsuarioRepository usuarioRepository;

    public JwtUsuarioConverter(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        if (jwt.getSubject() == null || jwt.getExpiresAt() == null) {
            throw new InvalidBearerTokenException("Token sem identificação ou expiração.");
        }

        Usuario usuario = usuarioRepository.findByEmail(jwt.getSubject())
                .filter(Usuario::isEnabled)
                .filter(conta -> conta.getSenhaHash() != null)
                .filter(conta -> conta.getId().toString().equals(jwt.getClaimAsString("uid")))
                .filter(conta -> conta.getTipo().name().equals(jwt.getClaimAsString("perfil")))
                .orElseThrow(() -> new InvalidBearerTokenException("Credencial inválida para a conta atual."));

        Long setorId = usuario.getSetor() == null ? null : usuario.getSetor().getId();
        var principal = new UsuarioAutenticado(usuario.getId(), usuario.getEmail(), usuario.getTipo(), setorId);
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, usuario.getAuthorities());
    }
}
