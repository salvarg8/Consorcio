package com.consorcio.gestion.repository;

import com.consorcio.gestion.entity.Infraccion;
import com.consorcio.gestion.enums.EstadoInfraccion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InfraccionRepository extends JpaRepository<Infraccion, Long>, JpaSpecificationExecutor<Infraccion> {

    @Query("SELECT i FROM Infraccion i WHERE i.unidadFuncional.consorcio.id = :consorcioId")
    Page<Infraccion> findByConsorcioId(@Param("consorcioId") Long consorcioId, Pageable pageable);

    @Query("SELECT i FROM Infraccion i WHERE i.id = :id AND i.unidadFuncional.consorcio.id = :consorcioId")
    Optional<Infraccion> findByIdAndConsorcioId(@Param("id") Long id, @Param("consorcioId") Long consorcioId);

    @Query("SELECT i.unidadFuncional.id FROM Infraccion i WHERE i.id = :id")
    Optional<Long> findUnidadFuncionalIdById(@Param("id") Long id);

    @Query("SELECT i FROM Infraccion i WHERE i.unidadFuncional.consorcio.id = :consorcioId "
            + "AND (i.unidadFuncional.propietario.id = :usuarioId OR i.unidadFuncional.inquilino.id = :usuarioId)")
    Page<Infraccion> findDelUsuario(@Param("usuarioId") Long usuarioId, @Param("consorcioId") Long consorcioId, Pageable pageable);

    @Query("SELECT i FROM Infraccion i WHERE i.unidadFuncional.consorcio.id = :consorcioId "
            + "AND i.estado = EstadoInfraccion.PENDIENTE AND i.liquidacionUnidad IS NULL AND i.fecha <= :hasta")
    List<Infraccion> findSinLiquidar(@Param("consorcioId") Long consorcioId, @Param("hasta") LocalDate hasta);

    List<Infraccion> findByLiquidacionUnidadIdOrderByFecha(Long liquidacionUnidadId);

    List<Infraccion> findByLiquidacionUnidadIdAndEstado(Long liquidacionUnidadId, EstadoInfraccion estado);
}
