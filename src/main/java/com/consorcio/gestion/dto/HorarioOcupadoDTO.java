package com.consorcio.gestion.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/** Franja reservada de un amenity, sin decir quién la reservó. */
public record HorarioOcupadoDTO(
        LocalDate fecha,
        LocalTime horaInicio,
        LocalTime horaFin
) {
}
