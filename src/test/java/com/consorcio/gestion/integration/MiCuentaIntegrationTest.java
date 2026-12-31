package com.consorcio.gestion.integration;

import com.consorcio.gestion.entity.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Cada vecino ve lo de sus unidades, sea propietario o inquilino, y nada de las demás. */
class MiCuentaIntegrationTest extends IntegrationTestBase {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void soloVeLosMovimientosDeSusUnidades() throws Exception {
        LocalDate hoy = LocalDate.now();
        post(adminA, "/reservations", Map.of("unidadFuncionalId", unidadA.getId(), "amenityId", amenityA.getId(),
                "fecha", hoy, "horaInicio", "10:00", "horaFin", "12:00")).andExpect(status().isCreated());
        post(adminA, "/infractions", Map.of("unidadFuncionalId", unidadA.getId(), "fecha", hoy,
                "motivo", "Ruidos", "montoPenalizacion", 300)).andExpect(status().isCreated());
        String liquidaciones = "/liquidaciones/%s?consorcioId=" + consorcioA.getId();
        cargarGasto(YearMonth.from(hoy), 1000);
        long id = data(post(adminA, liquidaciones.formatted("generar"),
                Map.of("periodo", YearMonth.from(hoy).toString()))).get("id").asLong();

        get(propietarioA, "/me/liquidaciones").andExpect(jsonPath("$.data.totalElements").value(0));
        post(adminA, liquidaciones.formatted(id + "/publicar"), Map.of("generarPagosPendientes", true)).andExpect(status().isOk());

        for (Usuario usuario : List.of(propietarioA, inquilinoA)) {
            get(usuario, "/me/units").andExpect(jsonPath("$.data.content[0].identificador").value("1A"));
            for (String recurso : List.of("units", "payments", "reservations", "infractions", "liquidaciones")) {
                get(usuario, "/me/" + recurso).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1));
            }
            get(usuario, "/me/liquidaciones").andExpect(jsonPath("$.data.content[0].totalPagar").value(800.0));
        }
        get(vecinoA, "/me/units").andExpect(jsonPath("$.data.content[0].identificador").value("1B"));
        for (String recurso : List.of("reservations", "infractions")) {
            get(vecinoA, "/me/" + recurso).andExpect(jsonPath("$.data.totalElements").value(0));
        }
        get(vecinoA, "/me/payments").andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].unidadFuncionalIdentificador").value("1B"));
    }

    @Test
    void editaSuNombrePeroNoSuRolNiSuEmail() throws Exception {
        put(inquilinoA, "/me", Map.of("nombre", "Nueva", "apellido", "Persona", "rol", "ADMIN", "email", "x@test.com"))
                .andExpect(status().isOk());
        get(inquilinoA, "/me").andExpect(jsonPath("$.data.nombre").value("Nueva"))
                .andExpect(jsonPath("$.data.rol").value("INQUILINO"))
                .andExpect(jsonPath("$.data.email").value(inquilinoA.getEmail()));
    }

    @Test
    void cambiaSuPasswordSoloConLaActual() throws Exception {
        tx.executeWithoutResult(s -> em.find(Usuario.class, vecinoA.getId()).setPassword(passwordEncoder.encode("vieja-clave")));
        put(vecinoA, "/me/password", Map.of("actual", "otra", "nueva", "nueva-clave")).andExpect(status().isBadRequest());
        put(vecinoA, "/me/password", Map.of("actual", "vieja-clave", "nueva", "corta")).andExpect(status().isBadRequest());
        put(vecinoA, "/me/password", Map.of("actual", "vieja-clave", "nueva", "nueva-clave")).andExpect(status().isOk());
        String guardada = tx.execute(s -> em.find(Usuario.class, vecinoA.getId()).getPassword());
        assertTrue(passwordEncoder.matches("nueva-clave", guardada));
    }
}
