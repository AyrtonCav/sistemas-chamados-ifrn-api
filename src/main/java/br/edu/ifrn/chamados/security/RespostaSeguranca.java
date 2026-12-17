package br.edu.ifrn.chamados.security;

import br.edu.ifrn.chamados.exception.StandardError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Instant;

@Component
public class RespostaSeguranca {

    private final ObjectMapper objectMapper;

    public RespostaSeguranca(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void naoAutenticado(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        escrever(request, response, HttpStatus.UNAUTHORIZED, "Token ausente ou inválido.");
    }

    public void proibido(HttpServletRequest request, HttpServletResponse response) throws IOException {
        escrever(request, response, HttpStatus.FORBIDDEN, "Acesso negado.");
    }

    private void escrever(HttpServletRequest request, HttpServletResponse response,
            HttpStatus status, String mensagem) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), new StandardError(
                Instant.now(), status.value(), status.getReasonPhrase(), mensagem, request.getRequestURI()));
    }
}
