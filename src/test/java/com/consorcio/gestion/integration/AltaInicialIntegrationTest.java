package com.consorcio.gestion.integration;

import com.consorcio.gestion.config.AltaInicialProperties;
import com.consorcio.gestion.repository.UsuarioRepository;
import com.consorcio.gestion.service.AltaInicialService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Con una base vacía propia: arrancar, ingresar y trabajar sin tocar SQL. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:vacia;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.alta-inicial.admin-email=primero@test.com",
        "app.alta-inicial.admin-password=clave-inicial"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AltaInicialIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private AltaInicialService altaInicialService;
    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    void elPrimerAdminIngresaYAdministraSusConsorcios() throws Exception {
        String login = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", "primero@test.com", "password", "clave-inicial"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = "Bearer " + json.readTree(login).at("/data/token").asText();

        String consorcios = mvc.perform(get("/api/v1/consorcios").header("Authorization", token))
                .andExpect(jsonPath("$.data.length()").value(1)).andReturn().getResponse().getContentAsString();
        long primero = json.readTree(consorcios).at("/data/0/id").asLong();
        long administracion = json.readTree(consorcios).at("/data/0/administracionId").asLong();

        mvc.perform(delete("/api/v1/consorcios/" + primero).header("Authorization", token)).andExpect(status().isBadRequest());

        mvc.perform(post("/api/v1/consorcios").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("nombre", "Segundo", "direccion", "Calle 2",
                        "ciudad", "CABA", "cuit", "30-12345678-9", "administracionId", administracion))))
                .andExpect(status().isCreated());
        // Quedó vinculado al segundo, así que puede eliminar el primero sin perder el acceso.
        mvc.perform(delete("/api/v1/consorcios/" + primero).header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/consorcios").header("Authorization", token))
                .andExpect(jsonPath("$.data.length()").value(1)).andExpect(jsonPath("$.data[0].nombre").value("Segundo"));
    }

    @Test
    void conUsuariosCargadosNoCreaNada() {
        altaInicialService.crearSiLaBaseEstaVacia(
                new AltaInicialProperties("otro@test.com", "otra-clave", "Otro", "Admin", "Otra", "Otro"));
        assertEquals(1, usuarioRepository.count());
    }
}
