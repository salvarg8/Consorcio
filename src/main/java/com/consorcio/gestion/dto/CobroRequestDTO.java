package com.consorcio.gestion.dto;

import com.consorcio.gestion.enums.MedioPago;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CobroRequestDTO(
        @NotNull(message = "La unidad es obligatoria")
        Long unidadFuncionalId,

        @NotNull(message = "La fecha es obligatoria")
        @PastOrPresent(message = "La fecha no puede ser futura")
        LocalDate fecha,

        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor a 0")
        @Digits(integer = 15, fraction = 2, message = "El monto admite hasta 2 decimales")
        BigDecimal monto,

        @NotNull(message = "El medio de pago es obligatorio")
        MedioPago medio,

        @Size(max = 255, message = "Las observaciones no pueden superar los 255 caracteres")
        String observaciones
) {
}
