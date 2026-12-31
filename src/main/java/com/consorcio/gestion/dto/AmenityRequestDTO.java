package com.consorcio.gestion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalTime;

public record AmenityRequestDTO(
        @NotBlank(message = "El nombre no puede estar vacío")
        String nombre,

        String descripcion,

        @NotNull(message = "La capacidad máxima no puede ser nula")
        @Positive(message = "La capacidad máxima debe ser un número positivo")
        Integer capacidadMaxima,

        Long consorcioId,

        @NotNull(message = "El costo no puede ser nulo")
        @PositiveOrZero(message = "El costo no puede ser negativo")
        BigDecimal costo,

        LocalTime horaApertura,

        LocalTime horaCierre,

        @Positive(message = "La anticipación máxima debe ser mayor a 0")
        Integer anticipacionMaximaDias,

        @Positive(message = "El cupo mensual debe ser mayor a 0")
        Integer maxReservasMesPorUnidad,

        boolean bloqueaMorosos
) {
}
