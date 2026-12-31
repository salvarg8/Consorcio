package com.consorcio.gestion.dto;

import lombok.Builder;

@Builder
public record AuthResponseDTO(
        /** Va en el header Authorization; dura poco. */
        String token,
        /** Pide otro token en /auth/refresh cuando vence el anterior. */
        String refreshToken,
        UsuarioResponseDTO usuario
) {
}
