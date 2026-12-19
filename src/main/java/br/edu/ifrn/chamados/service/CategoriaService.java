package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.CategoriaRequest;
import br.edu.ifrn.chamados.dto.CategoriaResponse;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.mapper.CategoriaMapper;
import br.edu.ifrn.chamados.model.Categoria;
import br.edu.ifrn.chamados.model.Setor;
import br.edu.ifrn.chamados.repository.CategoriaRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final SetorService setorService;
    private final CategoriaMapper categoriaMapper;

    public CategoriaService(
            CategoriaRepository categoriaRepository, SetorService setorService, CategoriaMapper categoriaMapper) {
        this.categoriaRepository = categoriaRepository;
        this.setorService = setorService;
        this.categoriaMapper = categoriaMapper;
    }

    @Transactional
    public CategoriaResponse create(CategoriaRequest request) {
        Categoria categoria = categoriaMapper.toEntity(request);
        categoria.setSetor(setorService.findById(request.setor().id()));
        return categoriaMapper.toResponse(categoriaRepository.save(categoria));
    }

    @Transactional(readOnly = true)
    public Page<CategoriaResponse> findAll(String nome, Long setorId, Pageable pageable) {
        String nomeFiltro = nome == null || nome.isBlank() ? null : nome;
        return categoriaRepository.findByFiltros(nomeFiltro, setorId, pageable).map(categoriaMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<CategoriaResponse> findBySetorId(Long setorId, Pageable pageable) {
        setorService.findById(setorId);
        return categoriaRepository.findBySetorId(setorId, pageable).map(categoriaMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public CategoriaResponse getById(Long id) {
        return categoriaMapper.toResponse(findById(id));
    }

    public Categoria findById(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Categoria não encontrada: " + id));
    }

    @Transactional
    public CategoriaResponse update(Long id, CategoriaRequest request) {
        Categoria categoria = findById(id);
        Setor setor = setorService.findById(request.setor().id());
        categoriaMapper.update(request, categoria);
        categoria.setSetor(setor);
        return categoriaMapper.toResponse(categoriaRepository.save(categoria));
    }

    public void delete(Long id) {
        Categoria categoria = findById(id);
        try {
            categoriaRepository.delete(categoria);
        } catch (DataIntegrityViolationException exception) {
            throw new RegraNegocioException(
                    "Não é possível excluir a categoria porque ela possui chamados vinculados.");
        }
    }
}
