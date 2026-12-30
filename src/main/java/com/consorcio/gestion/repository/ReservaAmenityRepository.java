package com.consorcio.gestion.repository;

import com.consorcio.gestion.dto.HorarioOcupadoDTO;
import com.consorcio.gestion.entity.ReservaAmenity;
import com.consorcio.gestion.enums.EstadoReserva;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface ReservaAmenityRepository extends JpaRepository<ReservaAmenity, Long>, JpaSpecificationExecutor<ReservaAmenity> {
    
    @Query("SELECT r FROM ReservaAmenity r WHERE r.unidadFuncional.consorcio.id = :consorcioId")
    Page<ReservaAmenity> findByConsorcioId(@Param("consorcioId") Long consorcioId, Pageable pageable);

    @Query("SELECT r FROM ReservaAmenity r WHERE r.id = :id AND r.unidadFuncional.consorcio.id = :consorcioId")
    Optional<ReservaAmenity> findByIdAndConsorcioId(@Param("id") Long id, @Param("consorcioId") Long consorcioId);

    @Query("SELECT r.unidadFuncional.id FROM ReservaAmenity r WHERE r.id = :id")
    Optional<Long> findUnidadFuncionalIdById(@Param("id") Long id);

    @Query("SELECT COUNT(r) > 0 FROM ReservaAmenity r WHERE r.amenity.id = :amenityId AND r.fecha = :fecha "
            + "AND r.horaInicio < :horaFin AND r.horaFin > :horaInicio AND r.estado <> EstadoReserva.CANCELADA")
    boolean existsSuperpuesta(@Param("amenityId") Long amenityId, @Param("fecha") LocalDate fecha,
                              @Param("horaInicio") LocalTime horaInicio, @Param("horaFin") LocalTime horaFin);

    @Query("SELECT COUNT(r) FROM ReservaAmenity r WHERE r.amenity.id = :amenityId AND r.unidadFuncional.id = :unidadId "
            + "AND r.fecha BETWEEN :desde AND :hasta AND r.estado <> EstadoReserva.CANCELADA")
    long countDeUnidad(@Param("amenityId") Long amenityId, @Param("unidadId") Long unidadId,
                       @Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    @Query("SELECT new com.consorcio.gestion.dto.HorarioOcupadoDTO(r.fecha, r.horaInicio, r.horaFin) FROM ReservaAmenity r "
            + "WHERE r.amenity.id = :amenityId AND r.fecha BETWEEN :desde AND :hasta "
            + "AND r.estado <> EstadoReserva.CANCELADA ORDER BY r.fecha, r.horaInicio")
    List<HorarioOcupadoDTO> findOcupados(@Param("amenityId") Long amenityId,
                                         @Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    @Query("SELECT r FROM ReservaAmenity r WHERE r.unidadFuncional.consorcio.id = :consorcioId "
            + "AND (r.unidadFuncional.propietario.id = :usuarioId OR r.unidadFuncional.inquilino.id = :usuarioId)")
    Page<ReservaAmenity> findDelUsuario(@Param("usuarioId") Long usuarioId, @Param("consorcioId") Long consorcioId,
                                        Pageable pageable);

    @Query("SELECT COALESCE(SUM(r.amenity.costo), 0) FROM ReservaAmenity r " +
            "WHERE r.unidadFuncional.id = :unidadId " +
            "AND r.fecha BETWEEN :startDate AND :endDate " +
            "AND r.estado = :estado")
    BigDecimal sumTotalForUnitInPeriod(
            @Param("unidadId") Long unidadId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("estado") EstadoReserva estado
    );
}
