package com.consorcio.gestion.repository;

import com.consorcio.gestion.dto.LiquidacionResumenDTO;
import com.consorcio.gestion.entity.LiquidacionMensual;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LiquidacionMensualRepository extends JpaRepository<LiquidacionMensual, Long> {
    Optional<LiquidacionMensual> findByConsorcioIdAndPeriodo(Long consorcioId, String periodo);

    @Query("SELECT new com.consorcio.gestion.dto.LiquidacionResumenDTO(l.id, l.periodo, l.estado, l.gastoComunMes, "
            + "COALESCE(SUM(d.totalPagar), 0)) FROM LiquidacionMensual l LEFT JOIN l.liquidacionesUnidad d "
            + "WHERE l.consorcio.id = :consorcioId "
            + "GROUP BY l.id, l.periodo, l.estado, l.gastoComunMes ORDER BY l.periodo DESC")
    List<LiquidacionResumenDTO> findResumen(@Param("consorcioId") Long consorcioId);

    /** Meses publicados cuyos cargos quedaron vinculados: lo que siga sin vincular ahí se cargó tarde. */
    @Query("SELECT l.periodo FROM LiquidacionMensual l WHERE l.consorcio.id = :consorcioId "
            + "AND l.estado = EstadoLiquidacion.PUBLICADA AND l.cargosVinculados = true")
    List<String> findPeriodosConCargosVinculados(@Param("consorcioId") Long consorcioId);

    /** Borrado físico, solo para borradores: con la baja lógica el período quedaría ocupado para siempre. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM liquidaciones_mensuales WHERE id = :id", nativeQuery = true)
    void deleteFisico(@Param("id") Long id);
}
