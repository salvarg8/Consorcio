package com.consorcio.gestion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambioPasswordRequestDTO(
        @NotBlank(message = "Ingresá tu contraseña actual")
        String actual,

        @NotBlank(message = "La contraseña nueva no puede estar vacía")
        @Size(min = 8, message = "La contraseña nueva debe tener al menos 8 caracteres")
        String nueva
) {
}
