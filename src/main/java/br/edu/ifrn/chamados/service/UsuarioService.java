package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.RegistroRequest;
import br.edu.ifrn.chamados.dto.UsuarioRequest;
import br.edu.ifrn.chamados.dto.UsuarioResponse;
import br.edu.ifrn.chamados.enums.TipoUsuario;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.mapper.UsuarioMapper;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SetorService setorService;
    private final UsuarioMapper usuarioMapper;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, SetorService setorService,
            UsuarioMapper usuarioMapper, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.setorService = setorService;
        this.usuarioMapper = usuarioMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UsuarioResponse registrar(RegistroRequest request) {
        verificarEmailLivre(request.email());
        Usuario usuario = usuarioMapper.toEntity(request);
        usuario.setTipo(TipoUsuario.SOLICITANTE);
        usuario.setSenhaHash(passwordEncoder.encode(request.senha()));
        return usuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UsuarioResponse create(UsuarioRequest request) {
        if (request.senha() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe a senha inicial do técnico.");
        }

        verificarEmailLivre(request.email());
        Usuario usuario = usuarioMapper.toEntity(request);
        usuario.setTipo(TipoUsuario.TECNICO);
        usuario.setSetor(setorService.findById(request.setor().id()));
        usuario.setSenhaHash(passwordEncoder.encode(request.senha()));
        return usuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    public Page<UsuarioResponse> findAll(String nome, TipoUsuario tipo, Long setorId, Pageable pageable) {
        String nomeFiltro = nome == null || nome.isBlank() ? null : nome;
        return usuarioRepository.findByFiltros(nomeFiltro, tipo, setorId, pageable).map(usuarioMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse getById(Long id) {
        return usuarioMapper.toResponse(findById(id));
    }

    public Usuario findById(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado: " + id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UsuarioResponse update(Long id, UsuarioRequest request) {
        Usuario usuario = tecnicoParaEdicao(id);
        if (usuarioRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw new RegraNegocioException("E-mail já cadastrado.");
        }

        usuarioMapper.update(request, usuario);
        usuario.setSetor(setorService.findById(request.setor().id()));
        if (request.senha() != null) {
            usuario.setSenhaHash(passwordEncoder.encode(request.senha()));
        }
        return usuarioMapper.toResponse(usuario);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void desativar(Long id) {
        tecnicoParaEdicao(id).setAtivo(false);
    }

    private Usuario tecnicoParaEdicao(Long id) {
        Usuario usuario = usuarioRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado: " + id));
        if (usuario.getTipo() != TipoUsuario.TECNICO) {
            throw new RegraNegocioException("A operação é exclusiva para contas de técnico.");
        }
        return usuario;
    }

    private void verificarEmailLivre(String email) {
        if (usuarioRepository.existsByEmail(email)) {
            throw new RegraNegocioException("E-mail já cadastrado.");
        }
    }
}
