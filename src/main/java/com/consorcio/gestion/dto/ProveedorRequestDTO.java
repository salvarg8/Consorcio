package com.consorcio.gestion.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProveedorRequestDTO(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar los 150 caracteres")
        String nombre,

        @Pattern(regexp = "^\\d{2}-?\\d{8}-?\\d$", message = "El CUIT debe tener 11 dígitos")
        String cuit,

        @Size(max = 150, message = "El servicio no puede superar los 150 caracteres")
        String servicio,

        @Size(max = 50, message = "El teléfono no puede superar los 50 caracteres")
        String telefono,

        @Email(message = "El email no es válido")
        String email
) {
}
