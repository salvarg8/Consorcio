package com.consorcio.gestion.dto;

import java.math.BigDecimal;

/** Lo que le toca a una unidad en una liquidación publicada. */
public record MiLiquidacionDTO(
        Long id,
        String periodo,
        String unidadFuncionalIdentificador,
        BigDecimal gastoComunMes,
        BigDecimal coeficienteAplicado,
        BigDecimal expensaBaseCalculada,
        BigDecimal totalOrdinarias,
        BigDecimal totalExtraordinarias,
        BigDecimal totalFondoReserva,
        BigDecimal totalPropietario,
        BigDecimal totalInfraccionesMes,
        BigDecimal totalAmenitiesMes,
        BigDecimal totalPagar,
        /** Deuda previa con intereses (negativa si era a favor); no está incluida en totalPagar. */
        BigDecimal saldoAnterior
) {
}
