package br.edu.ifrn.chamados.config;

import br.edu.ifrn.chamados.repository.UsuarioRepository;
import br.edu.ifrn.chamados.security.JwtUsuarioConverter;
import br.edu.ifrn.chamados.security.RespostaSeguranca;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, JwtUsuarioConverter jwtUsuario, RespostaSeguranca respostas) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((req, res, ex) -> respostas.naoAutenticado(req, res))
                        .accessDeniedHandler((req, res, ex) -> respostas.proibido(req, res)))
                .oauth2ResourceServer(bearer -> bearer
                        .authenticationEntryPoint((req, res, ex) -> respostas.naoAutenticado(req, res))
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtUsuario)))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/registrar", "/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/usuarios/{id}/chamados").hasAnyRole("ADMIN", "SOLICITANTE", "TECNICO")
                        .requestMatchers("/setores", "/setores/**", "/categorias", "/categorias/**",
                                "/usuarios", "/usuarios/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/chamados").hasRole("SOLICITANTE")
                        .requestMatchers(HttpMethod.POST, "/chamados/{id}/interacoes").hasAnyRole("SOLICITANTE", "TECNICO")
                        .requestMatchers(HttpMethod.PATCH, "/chamados/{id}/assumir", "/chamados/{id}/resolver").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.PATCH, "/chamados/{id}/cancelar").hasRole("SOLICITANTE")
                        .requestMatchers(HttpMethod.GET, "/chamados", "/chamados/{id}").hasAnyRole("ADMIN", "SOLICITANTE", "TECNICO")
                        .anyRequest().denyAll())
                .build();
    }

    @Bean
    public UserDetailsService userDetailsService(UsuarioRepository usuarioRepository) {
        return email -> usuarioRepository.findByEmail(email)
                .filter(usuario -> usuario.getSenhaHash() != null)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário sem credencial válida."));
    }

    @Bean
    public AuthenticationManager authenticationManager(
            UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }
}
