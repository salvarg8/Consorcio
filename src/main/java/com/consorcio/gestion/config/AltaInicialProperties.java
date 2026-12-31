package com.consorcio.gestion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Datos del primer administrador. Sin adminEmail no se crea nada. */
@ConfigurationProperties("app.alta-inicial")
public record AltaInicialProperties(
        String adminEmail,
        String adminPassword,
        String adminNombre,
        String adminApellido,
        String administracionNombre,
        String consorcioNombre
) {
}
