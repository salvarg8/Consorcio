package com.consorcio.gestion.dto;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record ConsorcioResponseDTO(
        Long id,
        String nombre,
        String direccion,
        String ciudad,
        String cuit,
        BigDecimal interesMensualMora,
        boolean activo,
        Long administracionId
) {
}
