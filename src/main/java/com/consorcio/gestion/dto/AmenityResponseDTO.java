package com.consorcio.gestion.dto;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalTime;

@Builder
public record AmenityResponseDTO(
        Long id,
        String nombre,
        String descripcion,
        Integer capacidadMaxima,
        BigDecimal costo,
        boolean habilitado,
        Long consorcioId,
        LocalTime horaApertura,
        LocalTime horaCierre,
        Integer anticipacionMaximaDias,
        Integer maxReservasMesPorUnidad,
        boolean bloqueaMorosos
) {
}
