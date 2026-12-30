package com.consorcio.gestion.repository;

import com.consorcio.gestion.entity.PagoPendiente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PagoPendienteRepository extends JpaRepository<PagoPendiente, Long>, JpaSpecificationExecutor<PagoPendiente> {

    @Query("SELECT p FROM PagoPendiente p WHERE p.unidadFuncional.consorcio.id = :consorcioId")
    Page<PagoPendiente> findByConsorcioId(@Param("consorcioId") Long consorcioId, Pageable pageable);

    @Query("SELECT p FROM PagoPendiente p WHERE p.id = :id AND p.unidadFuncional.consorcio.id = :consorcioId")
    Optional<PagoPendiente> findByIdAndConsorcioId(@Param("id") Long id, @Param("consorcioId") Long consorcioId);

    @Query("SELECT p.unidadFuncional.id FROM PagoPendiente p WHERE p.id = :id")
    Optional<Long> findUnidadFuncionalIdById(@Param("id") Long id);

    @Query("SELECT p FROM PagoPendiente p WHERE p.unidadFuncional.consorcio.id = :consorcioId "
            + "AND (p.unidadFuncional.propietario.id = :usuarioId OR p.unidadFuncional.inquilino.id = :usuarioId)")
    Page<PagoPendiente> findDelUsuario(@Param("usuarioId") Long usuarioId, @Param("consorcioId") Long consorcioId, Pageable pageable);

    @Query("SELECT COUNT(p) > 0 FROM PagoPendiente p WHERE p.unidadFuncional.id = :unidadId "
            + "AND p.estado <> EstadoPago.PAGADO AND p.fechaVencimiento < :hoy")
    boolean existsDeudaVencida(@Param("unidadId") Long unidadId, @Param("hoy") LocalDate hoy);

    @Query("SELECT p FROM PagoPendiente p WHERE p.unidadFuncional.id = :unidadId AND p.estado <> EstadoPago.PAGADO "
            + "ORDER BY p.fechaVencimiento, p.id")
    List<PagoPendiente> findImpagosDeUnidad(@Param("unidadId") Long unidadId);

    @Query("SELECT p FROM PagoPendiente p WHERE p.unidadFuncional.consorcio.id = :consorcioId "
            + "AND p.estado <> EstadoPago.PAGADO")
    List<PagoPendiente> findImpagosDeConsorcio(@Param("consorcioId") Long consorcioId);

    Optional<PagoPendiente> findFirstByLiquidacionUnidadId(Long liquidacionUnidadId);

    List<PagoPendiente> findByUnidadFuncionalId(Long unidadFuncionalId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE PagoPendiente p SET p.estado = EstadoPago.VENCIDO "
            + "WHERE p.estado = EstadoPago.PENDIENTE AND p.fechaVencimiento < :hoy")
    int marcarVencidos(@Param("hoy") LocalDate hoy);

    boolean existsByUnidadFuncionalIdAndConcepto(Long unidadFuncionalId, String concepto);
}
