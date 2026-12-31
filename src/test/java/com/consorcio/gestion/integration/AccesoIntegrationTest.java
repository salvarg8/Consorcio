package com.consorcio.gestion.integration;

import com.consorcio.gestion.entity.Usuario;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sesión renovable, invitación, recuperación de la contraseña y bloqueo por intentos fallidos. */
@TestPropertySource(properties = {"spring.mail.host=smtp.test", "app.mail.remitente=avisos@test.com",
        "app.url=https://sitio.test"})
class AccesoIntegrationTest extends IntegrationTestBase {

    private static final String CLAVE = "clave-1234";

    private final BlockingQueue<SimpleMailMessage> correos = new LinkedBlockingQueue<>();

    @Autowired
    private PasswordEncoder passwordEncoder;
    @MockBean
    private JavaMailSender mailSender;

    @BeforeEach
    void preparar() {
        doAnswer(i -> correos.add(i.getArgument(0))).when(mailSender).send(any(SimpleMailMessage.class));
        tx.executeWithoutResult(s -> em.find(Usuario.class, vecinoA.getId()).setPassword(passwordEncoder.encode(CLAVE)));
    }

    private ResultActions auth(String ruta, Map<String, Object> datos) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/" + ruta).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(datos)));
    }

    private ResultActions login(String email, String password) throws Exception {
        return auth("login", Map.of("email", email, "password", password));
    }

    private ResultActions renovar(String refreshToken) throws Exception {
        return auth("refresh", Map.of("refreshToken", refreshToken));
    }

    private String abrirSesion() throws Exception {
        return data(login(vecinoA.getEmail(), CLAVE).andExpect(status().isOk())).get("refreshToken").asText();
    }

    private String esperarLink(String destinatario) throws Exception {
        SimpleMailMessage correo = correos.poll(10, TimeUnit.SECONDS);
        assertThat(correo).isNotNull();
        assertThat(correo.getTo()).containsExactly(destinatario);
        String texto = correo.getText();
        assertThat(texto).contains("https://sitio.test/nueva-clave#");
        return texto.substring(texto.indexOf('#') + 1).split("\\s")[0];
    }

    @Test
    void laSesionSeRenuevaHastaCerrarla() throws Exception {
        String refresh = abrirSesion();
        JsonNode renovada = data(renovar(refresh).andExpect(status().isOk()));
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/me").header("Authorization", "Bearer " + renovada.get("token").asText()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.email").value(vecinoA.getEmail()));

        auth("logout", Map.of("refreshToken", refresh)).andExpect(status().isOk());
        renovar(refresh).andExpect(status().isUnauthorized());
        renovar("inventado").andExpect(status().isUnauthorized());
    }

    @Test
    void laBajaYElCambioDeClaveCierranLasSesiones() throws Exception {
        String otra = abrirSesion();
        String nueva = data(put(vecinoA, "/me/password", Map.of("actual", CLAVE, "nueva", "clave-nueva"))
                .andExpect(status().isOk())).get("refreshToken").asText();
        renovar(otra).andExpect(status().isUnauthorized());
        renovar(nueva).andExpect(status().isOk());

        delete(adminA, "/users/" + vecinoA.getId()).andExpect(status().isOk());
        renovar(nueva).andExpect(status().isUnauthorized());
    }

    @Test
    void recuperaLaClaveConUnLinkDeUnSoloUso() throws Exception {
        String sesion = abrirSesion();
        auth("forgot-password", Map.of("email", vecinoA.getEmail())).andExpect(status().isOk());
        String token = esperarLink(vecinoA.getEmail());

        // Un link no abre sesión, ni una sesión sirve como link.
        renovar(token).andExpect(status().isUnauthorized());
        auth("reset-password", Map.of("token", sesion, "password", "clave-nueva")).andExpect(status().isBadRequest());
        auth("reset-password", Map.of("token", token, "password", "corta")).andExpect(status().isBadRequest());

        auth("reset-password", Map.of("token", token, "password", "clave-nueva")).andExpect(status().isOk());
        auth("reset-password", Map.of("token", token, "password", "otra-clave")).andExpect(status().isBadRequest());
        renovar(sesion).andExpect(status().isUnauthorized());
        login(vecinoA.getEmail(), CLAVE).andExpect(status().isUnauthorized());
        login(vecinoA.getEmail(), "clave-nueva").andExpect(status().isOk());
    }

    @Test
    void unLinkVencidoNoSirve() throws Exception {
        auth("forgot-password", Map.of("email", vecinoA.getEmail())).andExpect(status().isOk());
        String token = esperarLink(vecinoA.getEmail());
        tx.executeWithoutResult(s -> em.createQuery("UPDATE TokenUsuario t SET t.venceEl = :ayer WHERE t.usuario.id = :id")
                .setParameter("ayer", java.time.LocalDateTime.now().minusDays(1)).setParameter("id", vecinoA.getId())
                .executeUpdate());
        auth("reset-password", Map.of("token", token, "password", "clave-nueva")).andExpect(status().isBadRequest());
    }

    @Test
    void recuperarNoRevelaSiElEmailExisteNiMandaDeMas() throws Exception {
        auth("forgot-password", Map.of("email", UUID.randomUUID() + "@test.com")).andExpect(status().isOk());
        auth("forgot-password", Map.of("email", vecinoA.getEmail())).andExpect(status().isOk());
        auth("forgot-password", Map.of("email", vecinoA.getEmail())).andExpect(status().isOk());
        esperarLink(vecinoA.getEmail());
        assertThat(correos.poll(500, TimeUnit.MILLISECONDS)).isNull();
    }

    @Test
    void crearUnUsuarioSinClaveLoInvita() throws Exception {
        String email = UUID.randomUUID() + "@test.com";
        Map<String, Object> datos = new HashMap<>(Map.of("nombre", "Leo", "apellido", "Paz", "email", email, "rol", "INQUILINO"));
        post(adminA, "/users", datos).andExpect(status().isCreated());
        auth("reset-password", Map.of("token", esperarLink(email), "password", CLAVE)).andExpect(status().isOk());
        login(email, CLAVE).andExpect(status().isOk());
    }

    @Test
    void variosIntentosFallidosBloqueanElIngreso() throws Exception {
        for (String email : new String[] {vecinoA.getEmail(), UUID.randomUUID() + "@test.com"}) {
            for (int i = 0; i < 5; i++) {
                login(email, "incorrecta").andExpect(status().isUnauthorized());
            }
            login(email, CLAVE).andExpect(status().isTooManyRequests());
        }
        // Recuperar la contraseña destraba el ingreso.
        auth("forgot-password", Map.of("email", vecinoA.getEmail())).andExpect(status().isOk());
        auth("reset-password", Map.of("token", esperarLink(vecinoA.getEmail()), "password", "clave-nueva"))
                .andExpect(status().isOk());
        login(vecinoA.getEmail(), "clave-nueva").andExpect(status().isOk());
    }
}
