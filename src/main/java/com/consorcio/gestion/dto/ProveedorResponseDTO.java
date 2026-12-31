package com.consorcio.gestion.dto;

public record ProveedorResponseDTO(
        Long id,
        String nombre,
        String cuit,
        String servicio,
        String telefono,
        String email
) {
}
