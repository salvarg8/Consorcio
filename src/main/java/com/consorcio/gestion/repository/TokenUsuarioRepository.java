package com.consorcio.gestion.repository;

import com.consorcio.gestion.entity.TokenUsuario;
import com.consorcio.gestion.enums.TipoToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface TokenUsuarioRepository extends JpaRepository<TokenUsuario, Long> {

    Optional<TokenUsuario> findByHashAndTipoAndVenceElAfter(String hash, TipoToken tipo, LocalDateTime ahora);

    boolean existsByUsuarioIdAndTipoAndCreatedAtAfter(Long usuarioId, TipoToken tipo, LocalDateTime desde);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM TokenUsuario t WHERE t.usuario.id = :usuarioId")
    void borrarDelUsuario(@Param("usuarioId") Long usuarioId);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM TokenUsuario t WHERE t.hash = :hash AND t.tipo = :tipo")
    void borrar(@Param("hash") String hash, @Param("tipo") TipoToken tipo);

    @Modifying
    @Query("DELETE FROM TokenUsuario t WHERE t.venceEl < :ahora")
    int borrarVencidos(@Param("ahora") LocalDateTime ahora);
}
