package com.consorcio.gestion.dto;

import com.consorcio.gestion.enums.PagadorGasto;
import com.consorcio.gestion.enums.RubroGasto;
import com.consorcio.gestion.enums.TipoGasto;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record GastoRequestDTO(
        @NotNull(message = "El período es obligatorio")
        @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "El período debe tener el formato YYYY-MM")
        String periodo,

        @NotNull(message = "La fecha es obligatoria")
        LocalDate fecha,

        @NotBlank(message = "La descripción es obligatoria")
        @Size(max = 255, message = "La descripción no puede superar los 255 caracteres")
        String descripcion,

        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor a 0")
        @Digits(integer = 15, fraction = 2, message = "El monto admite hasta 2 decimales")
        BigDecimal monto,

        @NotNull(message = "El rubro es obligatorio")
        RubroGasto rubro,

        @NotNull(message = "El tipo es obligatorio")
        TipoGasto tipo,

        /** Si no viene, las ordinarias son del inquilino y el resto del propietario. */
        PagadorGasto pagador,

        Long proveedorId
) {
}
