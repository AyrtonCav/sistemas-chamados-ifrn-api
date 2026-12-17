package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.ChamadoRequest;
import br.edu.ifrn.chamados.dto.ChamadoResponse;
import br.edu.ifrn.chamados.dto.InteracaoRequest;
import br.edu.ifrn.chamados.dto.InteracaoResponse;
import br.edu.ifrn.chamados.enums.Prioridade;
import br.edu.ifrn.chamados.enums.Status;
import br.edu.ifrn.chamados.enums.TipoUsuario;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.mapper.ChamadoMapper;
import br.edu.ifrn.chamados.mapper.InteracaoMapper;
import br.edu.ifrn.chamados.model.Chamado;
import br.edu.ifrn.chamados.model.Interacao;
import br.edu.ifrn.chamados.repository.ChamadoRepository;
import br.edu.ifrn.chamados.repository.InteracaoRepository;
import br.edu.ifrn.chamados.security.UsuarioAutenticado;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ChamadoService {

    private final ChamadoRepository chamadoRepository;
    private final UsuarioService usuarioService;
    private final CategoriaService categoriaService;
    private final InteracaoRepository interacaoRepository;
    private final ChamadoMapper chamadoMapper;
    private final InteracaoMapper interacaoMapper;

    public ChamadoService(ChamadoRepository chamadoRepository, UsuarioService usuarioService,
            CategoriaService categoriaService, InteracaoRepository interacaoRepository,
            ChamadoMapper chamadoMapper, InteracaoMapper interacaoMapper) {
        this.chamadoRepository = chamadoRepository;
        this.usuarioService = usuarioService;
        this.categoriaService = categoriaService;
        this.interacaoRepository = interacaoRepository;
        this.chamadoMapper = chamadoMapper;
        this.interacaoMapper = interacaoMapper;
    }

    @Transactional
    public ChamadoResponse create(UsuarioAutenticado ator, ChamadoRequest request) {
        Chamado chamado = chamadoMapper.toEntity(request);
        chamado.setSolicitante(usuarioService.findById(ator.id()));
        chamado.setCategoria(categoriaService.findById(request.categoria().id()));
        chamado.setStatus(Status.ABERTO);
        chamado.setDataAbertura(LocalDateTime.now());
        if (chamado.getPrioridade() == null) {
            chamado.setPrioridade(Prioridade.MEDIA);
        }

        return chamadoMapper.toResponse(chamadoRepository.save(chamado));
    }

    @Transactional
    public ChamadoResponse assumir(Long id, UsuarioAutenticado ator) {
        Chamado chamado = findByIdForUpdate(id);
        exigirSetorDoChamado(chamado, ator);
        if (chamado.getStatus() != Status.ABERTO) {
            throw new RegraNegocioException("Chamado não está aberto.");
        }

        chamado.setStatus(Status.EM_ATENDIMENTO);
        chamado.setTecnico(usuarioService.findById(ator.id()));
        return chamadoMapper.toResponse(chamado);
    }

    @Transactional
    public ChamadoResponse resolver(Long id, UsuarioAutenticado ator, String solucao) {
        Chamado chamado = findByIdForUpdate(id);
        exigirSetorDoChamado(chamado, ator);
        exigirTecnicoAtribuido(chamado, ator);
        if (chamado.getStatus() != Status.EM_ATENDIMENTO) {
            throw new RegraNegocioException("Chamado não está em atendimento.");
        }

        chamado.setStatus(Status.RESOLVIDO);
        chamado.setSolucao(solucao);
        chamado.setDataFechamento(LocalDateTime.now());
        return chamadoMapper.toResponse(chamado);
    }

    @Transactional
    public ChamadoResponse cancelar(Long id, UsuarioAutenticado ator) {
        Chamado chamado = findByIdForUpdate(id);
        exigirSolicitanteDoChamado(chamado, ator);
        if (chamado.getStatus() != Status.ABERTO) {
            throw new RegraNegocioException("Chamado não está aberto.");
        }

        chamado.setStatus(Status.CANCELADO);
        chamado.setDataFechamento(LocalDateTime.now());
        return chamadoMapper.toResponse(chamado);
    }

    @Transactional(readOnly = true)
    public Page<ChamadoResponse> findAll(UsuarioAutenticado ator, Status status, Prioridade prioridade,
            Long setorId, Long categoriaId, Long solicitanteId, Long tecnicoId,
            LocalDateTime dataInicio, LocalDateTime dataFim, Pageable pageable) {
        Long solicitanteVisivel = ator.tipo() == TipoUsuario.SOLICITANTE ? ator.id() : null;
        Long setorVisivel = ator.tipo() == TipoUsuario.TECNICO ? setorDoTecnico(ator) : null;
        return chamadoRepository.findByFiltros(status, prioridade, setorId, categoriaId, solicitanteId, tecnicoId,
                dataInicio, dataFim, solicitanteVisivel, setorVisivel, pageable).map(chamadoMapper::toListItem);
    }

    @Transactional(readOnly = true)
    public Page<ChamadoResponse> findByUsuario(UsuarioAutenticado ator, Long usuarioId, Status status,
            Pageable pageable) {
        if (ator.tipo() != TipoUsuario.ADMIN && !ator.id().equals(usuarioId)) {
            throw new AccessDeniedException("A listagem pertence a outro usuário.");
        }

        usuarioService.findById(usuarioId);
        Long setorVisivel = ator.tipo() == TipoUsuario.TECNICO ? setorDoTecnico(ator) : null;
        return chamadoRepository.findByUsuarioIdAndStatus(usuarioId, status, setorVisivel, pageable)
                .map(chamadoMapper::toListItem);
    }

    @Transactional
    public InteracaoResponse registrarInteracao(Long id, UsuarioAutenticado ator, InteracaoRequest request) {
        Chamado chamado = findByIdForUpdate(id);
        if (ator.tipo() == TipoUsuario.SOLICITANTE) {
            exigirSolicitanteDoChamado(chamado, ator);
        } else {
            exigirSetorDoChamado(chamado, ator);
            exigirTecnicoAtribuido(chamado, ator);
        }
        if (chamado.getStatus() == Status.RESOLVIDO || chamado.getStatus() == Status.CANCELADO) {
            throw new RegraNegocioException("Chamado encerrado não aceita interações.");
        }

        Interacao interacao = interacaoMapper.toEntity(request);
        interacao.setAutor(usuarioService.findById(ator.id()));
        interacao.setChamado(chamado);
        interacao.setDataHora(LocalDateTime.now());
        return interacaoMapper.toResponse(interacaoRepository.save(interacao));
    }

    @Transactional(readOnly = true)
    public ChamadoResponse findByIdComInteracoes(Long id, UsuarioAutenticado ator) {
        Chamado chamado = chamadoRepository.findByIdWithInteracoes(id)
                .orElseThrow(() -> new EntityNotFoundException("Chamado não encontrado: " + id));

        switch (ator.tipo()) {
            case ADMIN -> { }
            case SOLICITANTE -> exigirSolicitanteDoChamado(chamado, ator);
            case TECNICO -> exigirSetorDoChamado(chamado, ator);
        }
        return chamadoMapper.toResponse(chamado);
    }

    private Chamado findByIdForUpdate(Long id) {
        return chamadoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new EntityNotFoundException("Chamado não encontrado: " + id));
    }

    private void exigirSolicitanteDoChamado(Chamado chamado, UsuarioAutenticado ator) {
        if (!chamado.getSolicitante().getId().equals(ator.id())) {
            throw new AccessDeniedException("O chamado pertence a outro solicitante.");
        }
    }

    private void exigirSetorDoChamado(Chamado chamado, UsuarioAutenticado ator) {
        if (!setorDoTecnico(ator).equals(chamado.getCategoria().getSetor().getId())) {
            throw new AccessDeniedException("O chamado pertence a outro setor.");
        }
    }

    private Long setorDoTecnico(UsuarioAutenticado ator) {
        if (ator.setorId() == null) {
            throw new AccessDeniedException("O técnico não está vinculado a um setor.");
        }
        return ator.setorId();
    }

    private void exigirTecnicoAtribuido(Chamado chamado, UsuarioAutenticado ator) {
        if (chamado.getTecnico() == null || !chamado.getTecnico().getId().equals(ator.id())) {
            throw new AccessDeniedException("A operação exige o técnico atribuído ao chamado.");
        }
    }
}
