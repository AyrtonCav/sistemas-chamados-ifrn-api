package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.LoginRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import br.edu.ifrn.chamados.dto.LoginResponse;
import br.edu.ifrn.chamados.model.Usuario;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public LoginResponse autenticar(LoginRequest request) {
        var credenciais = UsernamePasswordAuthenticationToken.unauthenticated(
                request.email(), request.senha());

        var autenticacao = authenticationManager.authenticate(credenciais);
        Usuario usuario = (Usuario) autenticacao.getPrincipal();

        return jwtService.emitir(usuario);
    }
}