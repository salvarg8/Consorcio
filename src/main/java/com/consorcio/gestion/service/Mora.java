package com.consorcio.gestion.service;

import com.consorcio.gestion.entity.Imputacion;
import com.consorcio.gestion.entity.PagoPendiente;
import com.consorcio.gestion.entity.TasaMoraAnterior;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Interés simple por mora: la tasa mensual del consorcio se reparte en meses de 30 días. */
public final class Mora {

    private static final BigDecimal DIVISOR = BigDecimal.valueOf(100L * 30);

    private Mora() {
    }

    /** Interés impago de una deuda al día indicado. */
    public static BigDecimal interesAl(PagoPendiente deuda, LocalDate fecha) {
        BigDecimal acumulado = deuda.getInteresPendiente() != null ? deuda.getInteresPendiente() : BigDecimal.ZERO;
        return acumulado.add(interes(deuda.getSaldo(), deuda.getUnidadFuncional().getConsorcio().getInteresMensualMora(),
                desde(deuda), fecha));
    }

    /** Fija el interés devengado hasta la fecha, para que un cambio de saldo o de tasa rija solo desde ahí. */
    static void cerrarAl(PagoPendiente deuda, LocalDate fecha) {
        deuda.setInteresPendiente(interesAl(deuda, fecha));
        if (fecha.isAfter(desde(deuda))) {
            deuda.setInteresDesde(fecha);
        }
    }

    /**
     * Devuelve a la deuda capital e interés que un cobro anulado había cancelado, con el interés que ese capital
     * habría generado mientras tanto. Queda calculada hasta el último cambio de tasa: después rige la actual.
     */
    static void reponer(PagoPendiente deuda, Imputacion imputacion, List<TasaMoraAnterior> tasasAnteriores) {
        LocalDate hasta = desde(deuda);
        if (!tasasAnteriores.isEmpty()) {
            LocalDate ultimoCambio = tasasAnteriores.get(tasasAnteriores.size() - 1).getHasta();
            hasta = ultimoCambio.isAfter(hasta) ? ultimoCambio : hasta;
        }
        BigDecimal interes = interesAl(deuda, desde(deuda)).add(imputacion.getInteres());
        LocalDate tramoDesde = imputacion.getSinInteresDesde();
        for (TasaMoraAnterior anterior : tasasAnteriores) {
            LocalDate tramoHasta = anterior.getHasta().isBefore(hasta) ? anterior.getHasta() : hasta;
            if (tramoHasta.isAfter(tramoDesde)) {
                interes = interes.add(interes(imputacion.getCapital(), anterior.getTasa(), tramoDesde, tramoHasta));
                tramoDesde = tramoHasta;
            }
        }
        interes = interes.add(interes(imputacion.getCapital(),
                deuda.getUnidadFuncional().getConsorcio().getInteresMensualMora(), tramoDesde, hasta));

        deuda.setSaldo(deuda.getSaldo().add(imputacion.getCapital()));
        deuda.setInteresPendiente(interes);
        deuda.setInteresDesde(hasta);
    }

    private static BigDecimal interes(BigDecimal capital, BigDecimal tasa, LocalDate desde, LocalDate hasta) {
        long dias = ChronoUnit.DAYS.between(desde, hasta);
        if (tasa == null || dias <= 0 || capital.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return capital.multiply(tasa).multiply(BigDecimal.valueOf(dias)).divide(DIVISOR, 2, RoundingMode.HALF_UP);
    }

    static LocalDate desde(PagoPendiente deuda) {
        return deuda.getInteresDesde() != null ? deuda.getInteresDesde() : deuda.getFechaVencimiento();
    }
}
