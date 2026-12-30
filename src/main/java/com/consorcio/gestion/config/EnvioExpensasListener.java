package com.consorcio.gestion.config;

import com.consorcio.gestion.service.ExpensaService;
import com.consorcio.gestion.service.ExpensaService.EnvioExpensa;
import com.consorcio.gestion.service.LiquidacionPublicada;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.nio.charset.StandardCharsets;

/**
 * Manda por email la expensa de cada unidad cuando se publica la liquidación. Corre aparte y después de guardar:
 * un problema con el correo no frena ni deshace la publicación. Sin MAIL_HOST no manda nada.
 */
@Slf4j
@Component
@EnableAsync
@RequiredArgsConstructor
public class EnvioExpensasListener {

    private final ExpensaService expensaService;
    private final JavaMailSender mailSender;

    @Value("${spring.mail.host:}")
    private String servidor;
    @Value("${app.mail.remitente:}")
    private String remitente;

    @Async
    @TransactionalEventListener
    public void enviar(LiquidacionPublicada evento) {
        if (servidor.isBlank()) {
            log.info("Liquidación {}: no se mandan las expensas por email porque falta MAIL_HOST", evento.liquidacionId());
            return;
        }
        int enviados = 0;
        int fallidos = 0;
        for (EnvioExpensa envio : expensaService.prepararEnvios(evento.liquidacionId())) {
            // Un mensaje por persona, para no mostrarle a una el email de la otra.
            for (String destinatario : envio.destinatarios()) {
                try {
                    mailSender.send(armar(envio, destinatario));
                    enviados++;
                } catch (MailException | MessagingException e) {
                    fallidos++;
                    log.warn("Liquidación {}: no se pudo mandar {}: {}", evento.liquidacionId(), envio.pdf().nombre(),
                            e.getMessage());
                }
            }
        }
        log.info("Liquidación {}: {} expensas enviadas por email, {} con error", evento.liquidacionId(), enviados, fallidos);
    }

    private MimeMessage armar(EnvioExpensa envio, String destinatario) throws MessagingException {
        MimeMessage mensaje = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, StandardCharsets.UTF_8.name());
        helper.setFrom(remitente);
        helper.setTo(destinatario);
        helper.setSubject(envio.asunto());
        helper.setText(envio.texto());
        helper.addAttachment(envio.pdf().nombre(), new ByteArrayResource(envio.pdf().contenido()), "application/pdf");
        return mensaje;
    }
}
