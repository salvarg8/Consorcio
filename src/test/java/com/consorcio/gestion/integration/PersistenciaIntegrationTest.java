package com.consorcio.gestion.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Lo que se crea por la API tiene que poder consultarse después. */
class PersistenciaIntegrationTest extends IntegrationTestBase {

    private final LocalDate hoy = LocalDate.now();
    private final String periodo = YearMonth.from(hoy).toString();

    private long crearInfraccion() throws Exception {
        return data(post(adminA, "/infractions", Map.of("unidadFuncionalId", unidadA.getId(), "fecha", hoy,
                "motivo", "Ruidos", "montoPenalizacion", 5000)).andExpect(status().isCreated())).get("id").asLong();
    }

    private long crearPago() throws Exception {
        return data(post(adminA, "/payments", Map.of("unidadFuncionalId", unidadA.getId(), "concepto", "Extra",
                "monto", 100, "fechaVencimiento", hoy)).andExpect(status().isCreated())).get("id").asLong();
    }

    private Map<String, Object> reserva() {
        return Map.of("unidadFuncionalId", unidadA.getId(), "amenityId", amenityA.getId(), "fecha", hoy,
                "horaInicio", "10:00", "horaFin", "12:00");
    }

    private long crearReserva() throws Exception {
        return data(post(adminA, "/reservations", reserva()).andExpect(status().isCreated())).get("id").asLong();
    }

    @Test
    void infraccionPagoYReservaSeLeenDespuesDeCrearlos() throws Exception {
        get(adminA, "/infractions/" + crearInfraccion()).andExpect(status().isOk());
        get(adminA, "/payments/" + crearPago()).andExpect(status().isOk());
        get(adminA, "/reservations/" + crearReserva()).andExpect(status().isOk());

        for (String url : new String[]{"/infractions", "/payments", "/reservations"}) {
            get(adminA, url).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1));
        }
    }

    @Test
    void reservaSuperpuestaSeRechaza() throws Exception {
        crearReserva();
        post(adminA, "/reservations", reserva()).andExpect(status().isBadRequest());
    }

    @Test
    void liquidacionSumaMultasYAmenitiesYSePuedePublicar() throws Exception {
        crearInfraccion();
        patch(adminA, "/reservations/" + crearReserva() + "/confirm").andExpect(status().isOk());

        String consorcio = "?consorcioId=" + consorcioA.getId();
        cargarGasto(periodo, 10000);
        long id = data(post(adminA, "/liquidaciones/generar" + consorcio,
                Map.of("periodo", periodo)).andExpect(status().isCreated())).get("id").asLong();

        JsonNode detalles = data(get(adminA, "/liquidaciones/" + periodo + consorcio).andExpect(status().isOk()))
                .get("detalles");
        assertEquals(2, detalles.size());
        for (JsonNode detalle : detalles) {
            boolean esUnidadA = detalle.get("unidadFuncionalId").asLong() == unidadA.getId();
            assertEquals(esUnidadA ? 11500 : 5000, detalle.get("totalPagar").asInt());
        }

        post(adminA, "/liquidaciones/" + id + "/publicar" + consorcio, Map.of("generarPagosPendientes", true))
                .andExpect(status().isOk());
        get(adminA, "/payments").andExpect(jsonPath("$.data.totalElements").value(2));
    }

    @Test
    void asignarPropietarioEInquilinoFuncionaEnUnaUnidadConMovimientos() throws Exception {
        crearInfraccion();
        crearPago();
        crearReserva();

        patch(adminA, "/units/" + unidadA.getId() + "/assign-owner/" + vecinoA.getId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.propietario.id").value(vecinoA.getId()));
        patch(adminA, "/units/" + unidadA.getId() + "/assign-tenant/" + propietarioA.getId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.inquilino.id").value(propietarioA.getId()));
    }
}
