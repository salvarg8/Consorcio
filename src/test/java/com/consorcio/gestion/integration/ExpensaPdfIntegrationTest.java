package com.consorcio.gestion.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = {"spring.mail.host=smtp.test", "app.mail.remitente=expensas@test.com"})
class ExpensaPdfIntegrationTest extends IntegrationTestBase {

    private final LocalDate hoy = LocalDate.now();
    private final String periodo = YearMonth.from(hoy).toString();

    private final Set<String> intentos = ConcurrentHashMap.newKeySet();
    private volatile String rechazado;

    @MockBean
    private JavaMailSender mailSender;

    @BeforeEach
    void prepararCorreo() {
        when(mailSender.createMimeMessage()).thenAnswer(i -> new MimeMessage((Session) null));
        doAnswer(invocacion -> {
            MimeMessage mensaje = invocacion.getArgument(0);
            assertEquals(1, mensaje.getAllRecipients().length);
            String destinatario = mensaje.getAllRecipients()[0].toString();
            intentos.add(destinatario);
            if (destinatario.equals(rechazado)) {
                throw new MailSendException("rechazado");
            }
            return null;
        }).when(mailSender).send(any(MimeMessage.class));
    }

    private String url(String ruta) {
        return "/liquidaciones" + ruta + "?consorcioId=" + consorcioA.getId();
    }

    private JsonNode generar() throws Exception {
        cargarGasto(periodo, 1000);
        post(adminA, "/infractions", Map.of("unidadFuncionalId", unidadA.getId(), "fecha", hoy, "motivo", "Ruidos molestos",
                "montoPenalizacion", 300)).andExpect(status().isCreated());
        return data(post(adminA, url("/generar"), Map.of("periodo", periodo)).andExpect(status().isCreated()));
    }

    private void publicar(JsonNode liquidacion) throws Exception {
        post(adminA, url("/" + liquidacion.get("id").asLong() + "/publicar"),
                Map.of("generarPagosPendientes", true, "fechaVencimiento", hoy.plusDays(5))).andExpect(status().isOk());
        // Los mails salen en otro hilo: se esperan para que no lleguen durante el test siguiente.
        Set<String> esperados = Set.of(propietarioA.getEmail(), inquilinoA.getEmail(), vecinoA.getEmail());
        for (int i = 0; i < 100 && !intentos.containsAll(esperados); i++) {
            Thread.sleep(100);
        }
        assertEquals(esperados, intentos);
    }

    private String pdfDeUnidadA(JsonNode liquidacion) {
        for (JsonNode detalle : liquidacion.get("detalles")) {
            if (detalle.get("unidadFuncionalId").asLong() == unidadA.getId()) {
                return "/liquidaciones/unidades/" + detalle.get("id").asLong() + "/pdf";
            }
        }
        throw new AssertionError("Falta la unidad A");
    }

    @Test
    void elPdfDetallaGastosCargosYSaldoAnterior() throws Exception {
        cobrar(unidadA, 100, hoy);
        JsonNode liquidacion = generar();
        String pdf = pdfDeUnidadA(liquidacion);
        get(adminA, pdf).andExpect(status().isNotFound());
        publicar(liquidacion);

        byte[] contenido = get(inquilinoA, pdf).andExpect(status().isOk()).andExpect(content().contentType("application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        try (PdfReader lector = new PdfReader(contenido)) {
            String texto = new PdfTextExtractor(lector).getTextFromPage(1).replaceAll("\\s+", " ");
            for (String esperado : List.of("Unidad 1A", "Gastos del consorcio", "Ruidos molestos", "500,00", "300,00", "800,00",
                    "Saldo a favor anterior", "700,00", "1.000,00")) {
                assertTrue(texto.contains(esperado), () -> "Falta " + esperado + " en: " + texto);
            }
        }
    }

    @Test
    void cadaVecinoBajaSoloLaSuya() throws Exception {
        JsonNode liquidacion = generar();
        publicar(liquidacion);
        String pdf = pdfDeUnidadA(liquidacion);
        get(propietarioA, pdf).andExpect(status().isOk());
        get(encargadoA, pdf).andExpect(status().isOk());
        get(vecinoA, pdf).andExpect(status().isForbidden());
        get(usuarioB, pdf).andExpect(status().isForbidden());
        get(adminB, pdf).andExpect(status().isNotFound());
    }

    @Test
    void alPublicarMandaUnMailPorPersonaAunqueUnoFalle() throws Exception {
        rechazado = propietarioA.getEmail();
        publicar(generar());
    }

    @Test
    void unBorradorNoMandaNada() throws Exception {
        generar();
        Thread.sleep(500);
        assertEquals(Set.of(), intentos);
    }
}
