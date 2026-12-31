package com.consorcio.gestion.service;

import com.consorcio.gestion.config.AltaInicialProperties;

public interface AltaInicialService {

    /** Crea la administración, el primer consorcio y su admin, solo si todavía no hay usuarios. */
    void crearSiLaBaseEstaVacia(AltaInicialProperties datos);
}
