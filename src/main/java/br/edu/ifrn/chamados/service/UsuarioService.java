package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.UsuarioRequest;
import br.edu.ifrn.chamados.dto.UsuarioResponse;
import br.edu.ifrn.chamados.enums.TipoUsuario;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.mapper.UsuarioMapper;
import br.edu.ifrn.chamados.model.Setor;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SetorService setorService;
    private final UsuarioMapper usuarioMapper;

    public UsuarioService(
            UsuarioRepository usuarioRepository, SetorService setorService, UsuarioMapper usuarioMapper) {
        this.usuarioRepository = usuarioRepository;
        this.setorService = setorService;
        this.usuarioMapper = usuarioMapper;
    }

    @Transactional
    public UsuarioResponse create(UsuarioRequest request) {
        Usuario usuario = usuarioMapper.toEntity(request);
        if (usuarioRepository.existsByEmail(usuario.getEmail())) {
            throw emailDuplicado();
        }

        usuario.setSetor(resolveSetor(request));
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

    @Transactional
    public UsuarioResponse update(Long id, UsuarioRequest request) {
        Usuario usuario = findById(id);

        if (usuarioRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw emailDuplicado();
        }

        Setor setor = resolveSetor(request);
        usuarioMapper.update(request, usuario);
        usuario.setSetor(setor);
        return usuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    private Setor resolveSetor(UsuarioRequest request) {
        if (request.tipo() == TipoUsuario.SOLICITANTE) {
            return null;
        }

        if (request.tipo() != TipoUsuario.TECNICO) {
            throw new RegraNegocioException("Tipo de usuário é obrigatório.");
        }

        if (request.setor() == null) {
            throw new RegraNegocioException("Técnicos devem estar vinculados a um setor.");
        }

        return setorService.findById(request.setor().id());
    }

    private RegraNegocioException emailDuplicado() {
        return new RegraNegocioException("E-mail já cadastrado.");
    }
}
