package com.consorcio.gestion.repository;

import com.consorcio.gestion.entity.UnidadFuncional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UnidadFuncionalRepository extends JpaRepository<UnidadFuncional, Long> {

    @Query("SELECT u FROM UnidadFuncional u WHERE u.id = :id AND u.consorcio.id = :consorcioId AND u.activa = true")
    Optional<UnidadFuncional> findByIdAndConsorcioId(@Param("id") Long id, @Param("consorcioId") Long consorcioId);

    /** Incluye las dadas de baja, que pueden seguir debiendo. */
    @Query("SELECT u FROM UnidadFuncional u WHERE u.id = :id AND u.consorcio.id = :consorcioId")
    Optional<UnidadFuncional> findConBajasByIdAndConsorcioId(@Param("id") Long id, @Param("consorcioId") Long consorcioId);

    Optional<UnidadFuncional> findByIdentificadorAndConsorcioId(String identificador, Long consorcioId);

    boolean existsByIdentificadorAndConsorcioId(String identificador, Long consorcioId);

    @Query("SELECT u FROM UnidadFuncional u WHERE u.consorcio.id = :consorcioId AND u.activa = true")
    Page<UnidadFuncional> findByConsorcioId(@Param("consorcioId") Long consorcioId, Pageable pageable);

    /** Unidades del consorcio de las que el usuario es propietario o inquilino. */
    @Query("SELECT u FROM UnidadFuncional u WHERE u.consorcio.id = :consorcioId AND u.activa = true "
            + "AND (u.propietario.id = :usuarioId OR u.inquilino.id = :usuarioId)")
    Page<UnidadFuncional> findDelUsuario(@Param("usuarioId") Long usuarioId, @Param("consorcioId") Long consorcioId,
                                         Pageable pageable);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE UnidadFuncional u SET u.propietario = null WHERE u.propietario.id = :usuarioId")
    void quitarPropietario(@Param("usuarioId") Long usuarioId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE UnidadFuncional u SET u.inquilino = null WHERE u.inquilino.id = :usuarioId")
    void quitarInquilino(@Param("usuarioId") Long usuarioId);

    List<UnidadFuncional> findAllByConsorcioIdAndActivaTrue(Long consorcioId);

    boolean existsByIdAndPropietarioId(Long id, Long propietarioId);

    boolean existsByIdAndInquilinoId(Long id, Long inquilinoId);
}
