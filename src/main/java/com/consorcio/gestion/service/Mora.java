package com.consorcio.gestion.service;

import com.consorcio.gestion.entity.PagoPendiente;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Interés simple por mora: la tasa mensual del consorcio se reparte en meses de 30 días. */
public final class Mora {

    private static final BigDecimal DIVISOR = BigDecimal.valueOf(100L * 30);

    private Mora() {
    }

    /** Interés impago de una deuda al día indicado. */
    public static BigDecimal interesAl(PagoPendiente deuda, LocalDate fecha) {
        BigDecimal acumulado = deuda.getInteresPendiente() != null ? deuda.getInteresPendiente() : BigDecimal.ZERO;
        BigDecimal tasa = deuda.getUnidadFuncional().getConsorcio().getInteresMensualMora();
        long dias = ChronoUnit.DAYS.between(desde(deuda), fecha);
        if (tasa == null || dias <= 0 || deuda.getSaldo().signum() <= 0) {
            return acumulado;
        }
        return acumulado.add(deuda.getSaldo().multiply(tasa).multiply(BigDecimal.valueOf(dias))
                .divide(DIVISOR, 2, RoundingMode.HALF_UP));
    }

    /** Fija el interés devengado hasta la fecha, para que un cambio de saldo o de tasa rija solo desde ahí. */
    static void cerrarAl(PagoPendiente deuda, LocalDate fecha) {
        deuda.setInteresPendiente(interesAl(deuda, fecha));
        if (fecha.isAfter(desde(deuda))) {
            deuda.setInteresDesde(fecha);
        }
    }

    private static LocalDate desde(PagoPendiente deuda) {
        return deuda.getInteresDesde() != null ? deuda.getInteresDesde() : deuda.getFechaVencimiento();
    }
}
