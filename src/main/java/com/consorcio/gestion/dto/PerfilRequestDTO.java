package com.consorcio.gestion.dto;

import jakarta.validation.constraints.NotBlank;

public record PerfilRequestDTO(
        @NotBlank(message = "El nombre no puede estar vacío")
        String nombre,

        @NotBlank(message = "El apellido no puede estar vacío")
        String apellido
) {
}
