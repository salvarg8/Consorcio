package com.consorcio.gestion.config;

import com.consorcio.gestion.service.CorreoDeAcceso;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Manda los links de acceso aparte: la respuesta no tarda distinto según si el email existe. */
@Slf4j
@Component
@RequiredArgsConstructor
public class CorreoDeAccesoListener {

    private final JavaMailSender mailSender;

    @Value("${app.mail.remitente:}")
    private String remitente;

    @Async
    @TransactionalEventListener
    public void enviar(CorreoDeAcceso correo) {
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(correo.destinatario());
        mensaje.setSubject(correo.asunto());
        mensaje.setText(correo.texto());
        try {
            mailSender.send(mensaje);
        } catch (MailException e) {
            log.warn("No se pudo mandar el email \"{}\": {}", correo.asunto(), e.getMessage());
        }
    }
}
