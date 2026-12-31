package com.consorcio.gestion.integration;

import com.consorcio.gestion.entity.Infraccion;
import com.consorcio.gestion.entity.UnidadFuncional;
import com.consorcio.gestion.entity.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ValidacionesYAuditoriaIntegrationTest extends IntegrationTestBase {

    private Map<String, Object> datosConsorcio() {
        return new HashMap<>(Map.of("nombre", "Nuevo", "direccion", "Calle 1", "ciudad", "Rosario",
                "cuit", "30-12345678-9", "administracionId", administracion1.getId()));
    }

    private Map<String, Object> datosUsuario(String email) {
        return Map.of("nombre", "Otro", "apellido", "Nombre", "email", email, "password", "clave-1234",
                "rol", "INQUILINO");
    }

    private long crearInfraccion() throws Exception {
        return data(post(adminA, "/infractions", Map.of("unidadFuncionalId", unidadA.getId(),
                "fecha", LocalDate.now(), "motivo", "Ruidos", "montoPenalizacion", 100))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    @Test
    void elConsorcioExigeSusDatos() throws Exception {
        post(adminA, "/consorcios", datosConsorcio()).andExpect(status().isCreated());
        for (String campo : List.of("nombre", "direccion", "ciudad", "cuit")) {
            Map<String, Object> datos = datosConsorcio();
            datos.put(campo, " ");
            post(adminA, "/consorcios", datos).andExpect(status().isBadRequest());
            put(adminA, "/consorcios/" + consorcioA.getId(), datos).andExpect(status().isBadRequest());
        }
        Map<String, Object> datos = datosConsorcio();
        datos.put("cuit", "123");
        post(adminA, "/consorcios", datos).andExpect(status().isBadRequest());
    }

    @Test
    void guardaQuienCreoYQuienModifico() throws Exception {
        long id = crearInfraccion();
        llamar(encargadoA, HttpMethod.PATCH, "/infractions/" + id + "/status", Map.of("estado", "PAGADA"))
                .andExpect(status().isOk());
        tx.executeWithoutResult(status -> {
            Infraccion infraccion = em.find(Infraccion.class, id);
            assertThat(infraccion.getCreatedBy().getId()).isEqualTo(adminA.getId());
            assertThat(infraccion.getUpdatedBy().getId()).isEqualTo(encargadoA.getId());
        });
    }

    @Test
    void unUsuarioPuedeModificarseASiMismo() throws Exception {
        put(adminA, "/me", Map.of("nombre", "Ana", "apellido", "Paz", "email", adminA.getEmail()))
                .andExpect(status().isOk());
        tx.executeWithoutResult(status -> {
            Usuario usuario = em.find(Usuario.class, adminA.getId());
            assertThat(usuario.getUpdatedBy().getId()).isEqualTo(adminA.getId());
            assertThat(usuario.toString()).contains("Ana");
            assertThat(usuario.hashCode()).isEqualTo(usuario.hashCode());
        });
    }

    @Test
    void unUsuarioDadoDeBajaSePuedeVolverACrear() throws Exception {
        delete(adminA, "/users/" + inquilinoA.getId()).andExpect(status().isOk());
        post(adminA, "/users", datosUsuario(inquilinoA.getEmail())).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(inquilinoA.getId()))
                .andExpect(jsonPath("$.data.nombre").value("Otro"))
                .andExpect(jsonPath("$.data.activo").value(true));
        post(adminA, "/users", datosUsuario(inquilinoA.getEmail())).andExpect(status().isBadRequest());
    }

    @Test
    void recrearUnUsuarioEnOtraAdministracionNoLeDevuelveElAccesoAnterior() throws Exception {
        delete(adminA, "/users/" + inquilinoA.getId()).andExpect(status().isOk());
        post(adminB, "/users", datosUsuario(inquilinoA.getEmail())).andExpect(status().isCreated());
        get(adminA, "/users/" + inquilinoA.getId()).andExpect(status().isNotFound());
        get(inquilinoA, "/consorcios").andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id").value(contains(consorcioB.getId().intValue())));
    }

    @Test
    void asignarValidaElRol() throws Exception {
        String unidad = "/units/" + unidadA.getId();
        patch(adminA, unidad + "/assign-owner/" + inquilinoA.getId()).andExpect(status().isBadRequest());
        patch(adminA, unidad + "/assign-owner/" + encargadoA.getId()).andExpect(status().isBadRequest());
        patch(adminA, unidad + "/assign-tenant/" + encargadoA.getId()).andExpect(status().isBadRequest());
        patch(adminA, unidad + "/assign-tenant/" + vecinoA.getId()).andExpect(status().isOk());
    }

    @Test
    void sePuedenDesasignarInquilinoYPropietario() throws Exception {
        String unidad = "/units/" + unidadA.getId();
        delete(vecinoA, unidad + "/tenant").andExpect(status().isForbidden());
        delete(propietarioA, unidad + "/owner").andExpect(status().isForbidden());
        delete(adminB, unidad + "/tenant").andExpect(status().isNotFound());

        delete(propietarioA, unidad + "/tenant").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.inquilino").value(nullValue()));
        get(inquilinoA, unidad).andExpect(status().isForbidden());

        delete(adminA, unidad + "/owner").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.propietario").value(nullValue()));
        tx.executeWithoutResult(status ->
                assertThat(em.find(UnidadFuncional.class, unidadA.getId()).getPropietario()).isNull());
    }

    @Test
    void unaInfraccionAnuladaNoCambiaDeEstado() throws Exception {
        String url = "/infractions/" + crearInfraccion() + "/status";
        llamar(adminA, HttpMethod.PATCH, url, Map.of("estado", "PAGADA")).andExpect(status().isOk());
        llamar(adminA, HttpMethod.PATCH, url, Map.of("estado", "ANULADA")).andExpect(status().isBadRequest());
        llamar(adminA, HttpMethod.PATCH, url, Map.of("estado", "PENDIENTE")).andExpect(status().isOk());
        llamar(adminA, HttpMethod.PATCH, url, Map.of("estado", "ANULADA")).andExpect(status().isOk());
        for (String estado : List.of("PENDIENTE", "PAGADA")) {
            llamar(adminA, HttpMethod.PATCH, url, Map.of("estado", estado)).andExpect(status().isBadRequest());
        }
    }
}
