package br.edu.ifrn.chamados.repository;

import br.edu.ifrn.chamados.enums.TipoUsuario;
import br.edu.ifrn.chamados.model.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    @Query("SELECT u FROM Usuario u WHERE " +
            "(:nome IS NULL OR LOWER(u.nome) LIKE LOWER(CONCAT('%', CAST(:nome AS String), '%'))) AND " +
            "(:tipo IS NULL OR u.tipo = :tipo) AND " +
            "(:setorId IS NULL OR u.setor.id = :setorId)")
    Page<Usuario> findByFiltros(
            @Param("nome") String nome,
            @Param("tipo") TipoUsuario tipo,
            @Param("setorId") Long setorId,
            Pageable pageable
    );

    Optional<Usuario> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE u.id = :id")
    Optional<Usuario> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Transactional
    @Query(value = """
            INSERT INTO usuario (nome, email, matricula, tipo, senha_hash)
            VALUES ('Administrador', :email, :matricula, 'ADMIN', :senhaHash)
            ON CONFLICT (email) DO NOTHING
            """, nativeQuery = true)
    void inserirAdmin(@Param("email") String email, @Param("matricula") int matricula,
            @Param("senhaHash") String senhaHash);
}
