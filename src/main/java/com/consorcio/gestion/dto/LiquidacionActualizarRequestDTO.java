package com.consorcio.gestion.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record LiquidacionActualizarRequestDTO(
        @NotNull(message = "El gasto común del mes es obligatorio")
        @PositiveOrZero(message = "El gasto común no puede ser negativo")
        BigDecimal gastoComunMes
) {
}
