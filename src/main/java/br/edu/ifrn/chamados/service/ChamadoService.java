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
import br.edu.ifrn.chamados.model.Categoria;
import br.edu.ifrn.chamados.model.Chamado;
import br.edu.ifrn.chamados.model.Interacao;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.repository.ChamadoRepository;
import br.edu.ifrn.chamados.repository.InteracaoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class ChamadoService {

    private final ChamadoRepository chamadoRepository;
    private final UsuarioService usuarioService;
    private final CategoriaService categoriaService;
    private final InteracaoRepository interacaoRepository;
    private final ChamadoMapper chamadoMapper;
    private final InteracaoMapper interacaoMapper;

    public ChamadoService(
            ChamadoRepository chamadoRepository,
            UsuarioService usuarioService,
            CategoriaService categoriaService,
            InteracaoRepository interacaoRepository,
            ChamadoMapper chamadoMapper,
            InteracaoMapper interacaoMapper) {
        this.chamadoRepository = chamadoRepository;
        this.usuarioService = usuarioService;
        this.categoriaService = categoriaService;
        this.interacaoRepository = interacaoRepository;
        this.chamadoMapper = chamadoMapper;
        this.interacaoMapper = interacaoMapper;
    }

    @Transactional
    public ChamadoResponse create(ChamadoRequest request) {
        Usuario solicitante = findSolicitante(request.solicitante().id());
        Categoria categoria = categoriaService.findById(request.categoria().id());
        Chamado chamado = chamadoMapper.toEntity(request);

        chamado.setSolicitante(solicitante);
        chamado.setCategoria(categoria);
        chamado.setStatus(Status.ABERTO);
        chamado.setDataAbertura(LocalDateTime.now());

        if (chamado.getPrioridade() == null) {
            chamado.setPrioridade(Prioridade.MEDIA);
        }

        return chamadoMapper.toResponse(chamadoRepository.save(chamado));
    }

    @Transactional
    public ChamadoResponse assumir(Long id, Long tecnicoId) {
        Chamado chamado = findByIdForUpdate(id);
        Usuario tecnico = findTecnico(tecnicoId);

        if (chamado.getStatus() != Status.ABERTO) {
            throw new RegraNegocioException("Chamado não está aberto.");
        }

        if (tecnico.getSetor() == null || chamado.getCategoria() == null
                || chamado.getCategoria().getSetor() == null
                || !Objects.equals(tecnico.getSetor().getId(), chamado.getCategoria().getSetor().getId())) {
            throw new RegraNegocioException("Técnico de outro setor");
        }

        chamado.setStatus(Status.EM_ATENDIMENTO);
        chamado.setTecnico(tecnico);
        return chamadoMapper.toResponse(chamadoRepository.save(chamado));
    }

    @Transactional
    public ChamadoResponse resolver(Long id, Long tecnicoId, String solucao) {
        Chamado chamado = findByIdForUpdate(id);

        if (chamado.getStatus() != Status.EM_ATENDIMENTO) {
            throw new RegraNegocioException("Chamado não está em atendimento.");
        }

        if (chamado.getTecnico() == null || !Objects.equals(chamado.getTecnico().getId(), tecnicoId)) {
            throw new RegraNegocioException("Apenas o técnico atribuído pode resolver");
        }

        if (solucao == null || solucao.isBlank()) {
            throw new RegraNegocioException("Solução é obrigatória");
        }

        chamado.setStatus(Status.RESOLVIDO);
        chamado.setSolucao(solucao);
        chamado.setDataFechamento(LocalDateTime.now());
        return chamadoMapper.toResponse(chamadoRepository.save(chamado));
    }

    @Transactional
    public ChamadoResponse cancelar(Long id, Long solicitanteId) {
        Chamado chamado = findByIdForUpdate(id);

        if (chamado.getStatus() != Status.ABERTO) {
            throw new RegraNegocioException("Chamado não está aberto.");
        }

        if (chamado.getSolicitante() == null
                || !Objects.equals(chamado.getSolicitante().getId(), solicitanteId)) {
            throw new RegraNegocioException("Apenas o solicitante pode cancelar");
        }

        chamado.setStatus(Status.CANCELADO);
        chamado.setDataFechamento(LocalDateTime.now());
        return chamadoMapper.toResponse(chamadoRepository.save(chamado));
    }

    @Transactional(readOnly = true)
    public Page<ChamadoResponse> findAll(
            Status status,
            Prioridade prioridade,
            Long setorId,
            Long categoriaId,
            Long solicitanteId,
            Long tecnicoId,
            LocalDateTime dataInicio,
            LocalDateTime dataFim,
            Pageable pageable) {
        return chamadoRepository.findByFiltros(
                status, prioridade, setorId, categoriaId, solicitanteId, tecnicoId,
                dataInicio, dataFim, pageable).map(chamadoMapper::toListItem);
    }

    @Transactional(readOnly = true)
    public Page<ChamadoResponse> findByUsuario(Long usuarioId, Status status, Pageable pageable) {
        usuarioService.findById(usuarioId);
        return chamadoRepository.findByUsuarioIdAndStatus(usuarioId, status, pageable).map(chamadoMapper::toListItem);
    }

    @Transactional
    public InteracaoResponse registrarInteracao(Long id, InteracaoRequest request) {
        Chamado chamado = findByIdForUpdate(id);
        if (chamado.getStatus() == Status.RESOLVIDO || chamado.getStatus() == Status.CANCELADO) {
            throw new RegraNegocioException("Chamado encerrado não aceita interações.");
        }

        Usuario autor = usuarioService.findById(request.autorId());
        if (!autor.equals(chamado.getSolicitante()) && !autor.equals(chamado.getTecnico())) {
            throw new RegraNegocioException("Apenas o solicitante ou o técnico atribuído pode interagir.");
        }

        Interacao interacao = interacaoMapper.toEntity(request);
        interacao.setAutor(autor);
        interacao.setChamado(chamado);
        interacao.setDataHora(LocalDateTime.now());
        return interacaoMapper.toResponse(interacaoRepository.save(interacao));
    }

    private Chamado findByIdForUpdate(Long id) {
        return chamadoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new EntityNotFoundException("Chamado não encontrado: " + id));
    }

    @Transactional(readOnly = true)
    public ChamadoResponse findByIdComInteracoes(Long id) {
        Chamado chamado = chamadoRepository.findByIdWithInteracoes(id)
                .orElseThrow(() -> new EntityNotFoundException("Chamado não encontrado: " + id));
        return chamadoMapper.toResponse(chamado);
    }

    private Usuario findTecnico(Long tecnicoId) {
        try {
            Usuario tecnico = usuarioService.findById(tecnicoId);
            if (tecnico.getTipo() != TipoUsuario.TECNICO) {
                throw new RegraNegocioException("Usuário informado não é técnico.");
            }
            return tecnico;
        } catch (EntityNotFoundException exception) {
            throw new RegraNegocioException("Técnico não encontrado.");
        }
    }

    private Usuario findSolicitante(Long id) {
        Usuario solicitante = usuarioService.findById(id);
        if (solicitante.getTipo() != TipoUsuario.SOLICITANTE) {
            throw new RegraNegocioException("Apenas solicitantes podem abrir chamados.");
        }

        return solicitante;
    }
}
