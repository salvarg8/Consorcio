package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.LiquidacionMensualResponseDTO;
import com.consorcio.gestion.dto.LiquidacionResumenDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface LiquidacionService {
    LiquidacionMensualResponseDTO generar(String periodo, BigDecimal gastoComunMes, Long consorcioId);
    List<LiquidacionResumenDTO> findAllByConsorcioId(Long consorcioId);

    /** Cambia el gasto de un borrador y recalcula todo con las unidades, multas y reservas actuales. */
    LiquidacionMensualResponseDTO recalcular(Long id, BigDecimal gastoComunMes, Long consorcioId);

    /** Elimina un borrador y deja libre el período. */
    void anular(Long id, Long consorcioId);

    LiquidacionMensualResponseDTO publicar(Long id, Long consorcioId, boolean generarPagosPendientes, LocalDate fechaVencimiento);
    LiquidacionMensualResponseDTO getLiquidacionByPeriodo(String periodo, Long consorcioId);
}
