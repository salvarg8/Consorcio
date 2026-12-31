package com.consorcio.gestion.dto;

import java.math.BigDecimal;
import java.util.List;

/** El saldo es capital + interés al día de hoy; negativo si la unidad tiene plata a favor. */
public record EstadoCuentaDTO(
        Long unidadFuncionalId,
        String unidadFuncionalIdentificador,
        BigDecimal saldo,
        BigDecimal interes,
        List<MovimientoDTO> movimientos
) {
}
