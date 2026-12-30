package com.consorcio.gestion.integration;

import com.consorcio.gestion.entity.Usuario;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Errores de autenticación (401) y elección del consorcio con el header X-Consorcio-Id. */
class SesionYConsorcioActivoIntegrationTest extends IntegrationTestBase {

    @Autowired
    private PasswordEncoder passwordEncoder;

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password))));
    }

    private ResultActions conToken(String token) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/api/v1/amenities").header("Authorization", "Bearer " + token));
    }

    private ResultActions conConsorcio(Usuario usuario, String url, Object consorcioId) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/api/v1" + url).header("X-Consorcio-Id", consorcioId)
                .with(user(usuario.getEmail()).roles(usuario.getRol().name())));
    }

    @Test
    void loginIncorrectoDevuelve401() throws Exception {
        login(adminA.getEmail(), "incorrecta").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email o contraseña incorrectos"));
        login("nadie@test.com", "incorrecta").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email o contraseña incorrectos"));
    }

    @Test
    void elTokenDelLoginSirveHastaQueElUsuarioSeDaDeBaja() throws Exception {
        tx.executeWithoutResult(s -> em.find(Usuario.class, adminA.getId()).setPassword(passwordEncoder.encode("clave-1234")));
        String token = data(login(adminA.getEmail(), "clave-1234").andExpect(status().isOk())).get("token").asText();

        conToken(token).andExpect(status().isOk());
        tx.executeWithoutResult(s -> em.find(Usuario.class, adminA.getId()).setActivo(false));
        conToken(token).andExpect(status().isUnauthorized());
    }

    @Test
    void sinTokenOConTokenInvalidoDevuelve401() throws Exception {
        String vencido = Jwts.builder().setSubject(adminA.getEmail())
                .setExpiration(new Date(0))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(
                        "dGVzdC1vbmx5LXRlc3Qtb25seS10ZXN0LW9ubHktdGVzdC1vbmx5LXRlc3Q="))).compact();
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/amenities")).andExpect(status().isUnauthorized());
        conToken("basura").andExpect(status().isUnauthorized());
        conToken(vencido).andExpect(status().isUnauthorized());
    }

    @Test
    void aceptaPeticionesDelNavegadorAtravesDeUnProxy() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/amenities").header("Origin", "http://localhost:5173")
                .with(user(adminA.getEmail()).roles("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void laDocumentacionDeLaApiEsPublica() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/api-docs")).andExpect(status().isOk());
    }

    @Test
    void elHeaderEligeElConsorcio() throws Exception {
        conConsorcio(adminA, "/amenities", consorcioA.getId())
                .andExpect(jsonPath("$.data.content[*].id", contains(amenityA.getId().intValue())));
        conConsorcio(adminA, "/amenities", consorcioA2.getId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", empty()));
    }

    @Test
    void elHeaderNoPermiteEntrarAUnConsorcioAjeno() throws Exception {
        conConsorcio(adminA, "/amenities", consorcioB.getId()).andExpect(status().isForbidden());
        conConsorcio(encargadoA, "/units", consorcioA2.getId()).andExpect(status().isForbidden());
        conConsorcio(adminA, "/amenities", "abc").andExpect(status().isBadRequest());
    }

    @Test
    void cadaRolListaSoloSusConsorcios() throws Exception {
        for (Usuario usuario : new Usuario[] {encargadoA, propietarioA, inquilinoA}) {
            get(usuario, "/consorcios").andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[*].id", contains(consorcioA.getId().intValue())));
        }
    }

    @Test
    void editarUnUsuarioSinContrasenaConservaLaActual() throws Exception {
        Map<String, Object> datos = new HashMap<>(Map.of("nombre", "Ana", "apellido", "Paz",
                "email", vecinoA.getEmail(), "rol", "PROPIETARIO"));
        put(adminA, "/users/" + vecinoA.getId(), datos).andExpect(status().isOk());
        String guardada = tx.execute(s -> em.find(Usuario.class, vecinoA.getId()).getPassword());
        assertEquals("x", guardada);

        datos.put("email", "nuevo-" + vecinoA.getEmail());
        post(adminA, "/users", datos).andExpect(status().isBadRequest());
    }
}
