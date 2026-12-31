package com.consorcio.gestion.dto;

import com.consorcio.gestion.enums.MedioPago;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Un cobro tal como figura en su recibo: lo aplicado y lo que quedó a favor en ese momento. */
public record CobroResponseDTO(
        Long id,
        Long numero,
        Long unidadFuncionalId,
        String unidadFuncionalIdentificador,
        LocalDate fecha,
        BigDecimal monto,
        MedioPago medio,
        String observaciones,
        String registradoPor,
        List<ImputacionDTO> imputaciones,
        BigDecimal aFavor,
        /** null si el recibo está vigente. */
        AnulacionDTO anulacion
) {
}
