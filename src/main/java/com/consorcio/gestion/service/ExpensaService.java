package com.consorcio.gestion.service;

import java.util.List;

public interface ExpensaService {

    record ExpensaPdf(String nombre, byte[] contenido) {
    }

    /** Expensa lista para mandar a las personas de la unidad. */
    record EnvioExpensa(List<String> destinatarios, String asunto, String texto, ExpensaPdf pdf) {
    }

    /** PDF de la expensa de una unidad; solo de liquidaciones publicadas. */
    ExpensaPdf getPdf(Long liquidacionUnidadId, Long consorcioId);

    /** Un envío por unidad de la liquidación; las que no tienen propietario ni inquilino activos no figuran. */
    List<EnvioExpensa> prepararEnvios(Long liquidacionId);
}
