package com.consorcio.gestion.service;

/** Aviso interno: hay que mandar un email con un link para definir la contraseña. */
public record CorreoDeAcceso(String destinatario, String asunto, String texto) {
}
