package com.consorcio.gestion.dto;

import com.consorcio.gestion.enums.PagadorGasto;
import com.consorcio.gestion.enums.RubroGasto;
import com.consorcio.gestion.enums.TipoGasto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record GastoResponseDTO(
        Long id,
        String periodo,
        LocalDate fecha,
        String descripcion,
        BigDecimal monto,
        RubroGasto rubro,
        TipoGasto tipo,
        PagadorGasto pagador,
        Long proveedorId,
        String proveedorNombre,
        String comprobanteNombre
) {
}
