package com.consorcio.gestion.integration;

import com.consorcio.gestion.service.PagoPendienteService;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CicloLiquidacionIntegrationTest extends IntegrationTestBase {

    private final LocalDate hoy = LocalDate.now();
    private final String periodo = YearMonth.from(hoy).toString();

    @Autowired
    private PagoPendienteService pagoPendienteService;

    private String url(String ruta) {
        return "/liquidaciones" + ruta + "?consorcioId=" + consorcioA.getId();
    }

    private long generar(Object gasto) throws Exception {
        return data(post(adminA, url("/generar"), Map.of("periodo", periodo, "gastoComunMes", gasto))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private ResultActions publicar(long id, LocalDate vencimiento) throws Exception {
        return post(adminA, url("/" + id + "/publicar"),
                Map.of("generarPagosPendientes", true, "fechaVencimiento", vencimiento));
    }

    private long multar(int monto) throws Exception {
        return data(post(adminA, "/infractions", Map.of("unidadFuncionalId", unidadA.getId(), "fecha", hoy,
                "motivo", "Ruidos", "montoPenalizacion", monto)).andExpect(status().isCreated())).get("id").asLong();
    }

    private ResultActions cambiarMulta(long id, String estado) throws Exception {
        return llamar(adminA, HttpMethod.PATCH, "/infractions/" + id + "/status", Map.of("estado", estado));
    }

    private JsonNode pagoDeUnidadA() throws Exception {
        for (JsonNode pago : data(get(adminA, "/payments")).get("content")) {
            if (pago.get("unidadFuncionalId").asLong() == unidadA.getId()) {
                return pago;
            }
        }
        throw new AssertionError("La unidad A no tiene pagos");
    }

    @Test
    void elBorradorSeRecalculaYSeAnulaDejandoLibreElPeriodo() throws Exception {
        long id = generar(1000);
        multar(300);
        put(adminA, url("/" + id), Map.of("gastoComunMes", 2000)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gastoComunMes").value(2000)).andExpect(jsonPath("$.data.detalles.length()").value(2));
        get(adminA, url("")).andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].totalPagar").value(2300.0));

        delete(adminA, url("/" + id)).andExpect(status().isOk());
        get(adminA, url("/" + periodo)).andExpect(status().isNotFound());
        generar(500);
    }

    @Test
    void noSePublicaUnBorradorDesactualizado() throws Exception {
        long id = generar(1000);
        multar(300);
        publicar(id, hoy).andExpect(status().isBadRequest());
        put(adminA, url("/" + id), Map.of("gastoComunMes", 1000)).andExpect(status().isOk());
        publicar(id, hoy).andExpect(status().isOk());
    }

    @Test
    void loPublicadoNoSeRecalculaNiSeAnula() throws Exception {
        long id = generar(1000);
        publicar(id, hoy).andExpect(status().isOk());
        put(adminA, url("/" + id), Map.of("gastoComunMes", 1)).andExpect(status().isBadRequest());
        delete(adminA, url("/" + id)).andExpect(status().isBadRequest());
        publicar(id, hoy).andExpect(status().isBadRequest());
    }

    @Test
    void laMultaLiquidadaSeSaldaConElPagoDeLasExpensas() throws Exception {
        long multa = multar(300);
        publicar(generar(1000), hoy.plusDays(5)).andExpect(status().isOk());
        get(adminA, "/infractions/" + multa).andExpect(jsonPath("$.data.periodoLiquidado").value(periodo))
                .andExpect(jsonPath("$.data.estado").value("PENDIENTE"));
        cambiarMulta(multa, "ANULADA").andExpect(status().isBadRequest());

        JsonNode pago = pagoDeUnidadA();
        assertEquals(800, pago.get("monto").asInt());
        assertEquals(hoy.plusDays(5).toString(), pago.get("fechaVencimiento").asText());
        patch(adminA, "/payments/" + pago.get("id").asLong() + "/pay").andExpect(status().isOk());
        get(adminA, "/infractions/" + multa).andExpect(jsonPath("$.data.estado").value("PAGADA"));
    }

    @Test
    void laTareaProgramadaGuardaElEstadoVencido() throws Exception {
        long id = data(post(adminA, "/payments", Map.of("unidadFuncionalId", unidadA.getId(), "concepto", "Extra",
                "monto", 100, "fechaVencimiento", hoy)).andExpect(status().isCreated())).get("id").asLong();
        String estado = "SELECT p.estado FROM PagoPendiente p WHERE p.id = :id";
        pagoPendienteService.marcarVencidos();
        assertEquals("PENDIENTE", em.createQuery(estado).setParameter("id", id).getSingleResult().toString());

        tx.executeWithoutResult(s -> em.createQuery("UPDATE PagoPendiente p SET p.fechaVencimiento = :ayer WHERE p.id = :id")
                .setParameter("ayer", hoy.minusDays(1)).setParameter("id", id).executeUpdate());
        pagoPendienteService.marcarVencidos();
        assertEquals("VENCIDO", em.createQuery(estado).setParameter("id", id).getSingleResult().toString());
    }
}
