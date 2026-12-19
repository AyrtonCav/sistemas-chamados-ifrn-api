package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.dto.RegistroRequest;
import br.edu.ifrn.chamados.dto.UsuarioRequest;
import br.edu.ifrn.chamados.dto.UsuarioResponse;
import br.edu.ifrn.chamados.model.Usuario;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UsuarioMapper {

    @Mapping(target = "setorId", source = "setor.id")
    @Mapping(target = "setorNome", source = "setor.nome")
    UsuarioResponse toResponse(Usuario entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "interacoes", ignore = true)
    @Mapping(target = "senhaHash", ignore = true)
    @Mapping(target = "ativo", ignore = true)
    @Mapping(target = "authorities", ignore = true)
    @Mapping(target = "tipo", ignore = true)
    Usuario toEntity(UsuarioRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tipo", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "interacoes", ignore = true)
    @Mapping(target = "senhaHash", ignore = true)
    @Mapping(target = "ativo", ignore = true)
    @Mapping(target = "authorities", ignore = true)
    Usuario toEntity(RegistroRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "interacoes", ignore = true)
    @Mapping(target = "senhaHash", ignore = true)
    @Mapping(target = "ativo", ignore = true)
    @Mapping(target = "authorities", ignore = true)
    @Mapping(target = "tipo", ignore = true)
    void update(UsuarioRequest request, @MappingTarget Usuario entity);
}
