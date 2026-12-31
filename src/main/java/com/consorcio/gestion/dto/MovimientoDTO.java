package com.consorcio.gestion.dto;

import com.consorcio.gestion.enums.TipoMovimiento;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Renglón de la cuenta corriente. El saldo es lo que se debe después del movimiento. */
public record MovimientoDTO(
        int id,
        LocalDate fecha,
        TipoMovimiento tipo,
        String concepto,
        BigDecimal debe,
        BigDecimal haber,
        BigDecimal saldo,
        /** Recibo del movimiento, o null. */
        Long cobroId
) {
}
