package com.consorcio.gestion.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record ConsorcioRequestDTO(
        String nombre,
        String direccion,
        String ciudad,
        String cuit,

        /** Porcentaje mensual por mora. Si no viene, se conserva el que había. */
        @DecimalMin(value = "0", message = "El interés no puede ser negativo")
        @DecimalMax(value = "100", message = "El interés no puede superar el 100 % mensual")
        @Digits(integer = 3, fraction = 2, message = "El interés admite hasta 2 decimales")
        BigDecimal interesMensualMora,

        Long administracionId
) {
}
