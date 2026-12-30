package com.consorcio.gestion.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Dar de baja un registro no puede romper los listados que lo mencionan. */
class BajasIntegrationTest extends IntegrationTestBase {

    @BeforeEach
    void crearMovimientos() throws Exception {
        post(adminA, "/reservations", Map.of("unidadFuncionalId", unidadA.getId(), "amenityId", amenityA.getId(),
                "fecha", LocalDate.now(), "horaInicio", "10:00", "horaFin", "12:00")).andExpect(status().isCreated());
        post(adminA, "/payments", Map.of("unidadFuncionalId", unidadA.getId(), "concepto", "Extra",
                "monto", 100, "fechaVencimiento", LocalDate.now())).andExpect(status().isCreated());
    }

    @Test
    void bajaDeAmenityConservaSusReservas() throws Exception {
        delete(adminA, "/amenities/" + amenityA.getId()).andExpect(status().isOk());
        get(adminA, "/reservations").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].amenityNombre").value("SUM"));
    }

    @Test
    void bajaDePropietarioNoRompeLasUnidades() throws Exception {
        delete(adminA, "/users/" + propietarioA.getId()).andExpect(status().isOk());
        get(adminA, "/units").andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[?(@.identificador == '1A')].propietario").value(contains(nullValue())));
    }

    @Test
    void unaUnidadDadaDeBajaSePuedeVolverACrear() throws Exception {
        delete(adminA, "/units/" + unidadA.getId()).andExpect(status().isOk());
        Map<String, Object> unidad = Map.of("identificador", "1A", "piso", 3, "coeficiente", 0.5);
        post(adminA, "/units", unidad).andExpect(status().isCreated()).andExpect(jsonPath("$.data.piso").value(3))
                .andExpect(jsonPath("$.data.propietario").value(nullValue()));
        post(adminA, "/units", unidad).andExpect(status().isBadRequest());
    }

    @Test
    void bajaDeUnidadConservaSusPagos() throws Exception {
        delete(adminA, "/units/" + unidadA.getId()).andExpect(status().isOk());
        get(adminA, "/payments").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].unidadFuncionalIdentificador").value("1A"));
    }
}
