package com.consorcio.gestion.dto;

import java.time.LocalDate;

public record AnulacionDTO(LocalDate fecha, String motivo, String anuladoPor) {
}
