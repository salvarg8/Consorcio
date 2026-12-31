package com.consorcio.gestion.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequestDTO(
        @NotBlank(message = "Falta el token de la sesión")
        String refreshToken
) {
}
