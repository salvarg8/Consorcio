package com.consorcio.gestion.dto;

import com.consorcio.gestion.enums.EstadoLiquidacion;

import java.math.BigDecimal;

public record LiquidacionResumenDTO(
        Long id,
        String periodo,
        EstadoLiquidacion estado,
        BigDecimal gastoComunMes,
        BigDecimal totalPagar
) {
}
