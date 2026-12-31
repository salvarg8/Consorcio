package com.consorcio.gestion.dto;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record ConsorcioRequestDTO(
        @NotBlank(message = "El nombre no puede estar vacío")
        @Size(max = 255, message = "El nombre admite hasta 255 caracteres")
        String nombre,

        @NotBlank(message = "La dirección no puede estar vacía")
        @Size(max = 255, message = "La dirección admite hasta 255 caracteres")
        String direccion,

        @NotBlank(message = "La ciudad no puede estar vacía")
        @Size(max = 255, message = "La ciudad admite hasta 255 caracteres")
        String ciudad,

        @NotBlank(message = "El CUIT no puede estar vacío")
        @Pattern(regexp = "|\\d{2}-?\\d{8}-?\\d", message = "El CUIT tiene 11 números, por ejemplo 30-12345678-9")
        String cuit,

        /** Porcentaje mensual por mora. Si no viene, se conserva el que había. */
        @DecimalMin(value = "0", message = "El interés no puede ser negativo")
        @DecimalMax(value = "100", message = "El interés no puede superar el 100 % mensual")
        @Digits(integer = 3, fraction = 2, message = "El interés admite hasta 2 decimales")
        BigDecimal interesMensualMora,

        Long administracionId
) {
}
