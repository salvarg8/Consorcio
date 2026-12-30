package com.consorcio.gestion.repository;

import com.consorcio.gestion.dto.MiLiquidacionDTO;
import com.consorcio.gestion.entity.LiquidacionUnidad;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LiquidacionUnidadRepository extends JpaRepository<LiquidacionUnidad, Long> {

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM liquidaciones_unidad WHERE liquidacion_mensual_id = :liquidacionId", nativeQuery = true)
    void deleteFisicoPorLiquidacion(@Param("liquidacionId") Long liquidacionId);

    @Query("SELECT d FROM LiquidacionUnidad d WHERE d.id = :id AND d.liquidacionMensual.consorcio.id = :consorcioId "
            + "AND d.liquidacionMensual.estado = EstadoLiquidacion.PUBLICADA")
    Optional<LiquidacionUnidad> findPublicada(@Param("id") Long id, @Param("consorcioId") Long consorcioId);

    @Query("SELECT d.unidadFuncional.id FROM LiquidacionUnidad d WHERE d.id = :id")
    Optional<Long> findUnidadFuncionalIdById(@Param("id") Long id);

    List<LiquidacionUnidad> findByLiquidacionMensualId(Long liquidacionMensualId);

    @Query("SELECT new com.consorcio.gestion.dto.MiLiquidacionDTO(d.id, l.periodo, u.identificador, l.gastoComunMes, "
            + "d.coeficienteAplicado, d.expensaBaseCalculada, d.totalOrdinarias, d.totalExtraordinarias, d.totalFondoReserva, "
            + "d.totalPropietario, d.totalInfraccionesMes, d.totalAmenitiesMes, d.totalPagar, d.saldoAnterior) "
            + "FROM LiquidacionUnidad d JOIN d.liquidacionMensual l JOIN d.unidadFuncional u "
            + "WHERE l.consorcio.id = :consorcioId AND l.estado = EstadoLiquidacion.PUBLICADA "
            + "AND (u.propietario.id = :usuarioId OR u.inquilino.id = :usuarioId)")
    Page<MiLiquidacionDTO> findPublicadasDelUsuario(@Param("usuarioId") Long usuarioId,
                                                    @Param("consorcioId") Long consorcioId, Pageable pageable);
}
