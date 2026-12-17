package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.SetorPatchRequest;
import br.edu.ifrn.chamados.dto.SetorRequest;
import br.edu.ifrn.chamados.dto.SetorResponse;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.mapper.SetorMapper;
import br.edu.ifrn.chamados.model.Setor;
import br.edu.ifrn.chamados.repository.SetorRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SetorService {

    private final SetorRepository setorRepository;
    private final SetorMapper setorMapper;

    public SetorService(SetorRepository setorRepository, SetorMapper setorMapper) {
        this.setorRepository = setorRepository;
        this.setorMapper = setorMapper;
    }

    public SetorResponse create(SetorRequest request) {
        Setor setor = setorMapper.toEntity(request);
        return setorMapper.toResponse(setorRepository.save(setor));
    }

    public Page<SetorResponse> findAll(String nome, Pageable pageable) {
        if (nome == null || nome.isBlank()) {
            return setorRepository.findAll(pageable).map(setorMapper::toResponse);
        }

        return setorRepository.findByNomeContainingIgnoreCase(nome, pageable)
                .map(setorMapper::toResponse);
    }

    public SetorResponse getById(Long id) {
        return setorMapper.toResponse(findById(id));
    }

    public Setor findById(Long id) {
        return setorRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Setor não encontrado: " + id));
    }

    @Transactional
    public SetorResponse update(Long id, SetorRequest request) {
        Setor setor = findById(id);
        setorMapper.update(request, setor);
        return setorMapper.toResponse(setorRepository.save(setor));
    }

    @Transactional
    public SetorResponse patch(Long id, SetorPatchRequest request) {
        Setor setor = findById(id);
        setorMapper.patch(request, setor);
        return setorMapper.toResponse(setor);
    }

    public void delete(Long id) {
        try {
            setorRepository.deleteById(id);
        } catch (DataIntegrityViolationException exception) {
            throw new RegraNegocioException(
                    "Não é possível excluir o setor porque ele possui registros associados.");
        }
    }
}
