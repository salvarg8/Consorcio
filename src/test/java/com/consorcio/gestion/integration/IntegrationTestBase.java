package com.consorcio.gestion.integration;

import com.consorcio.gestion.security.UsuarioPrincipal;
import com.consorcio.gestion.entity.Administracion;
import com.consorcio.gestion.entity.Amenity;
import com.consorcio.gestion.entity.Consorcio;
import com.consorcio.gestion.entity.UnidadFuncional;
import com.consorcio.gestion.entity.Usuario;
import com.consorcio.gestion.enums.RolUsuario;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Levanta la aplicación completa contra H2. Los datos se confirman (sin rollback) para que cada
 * petición lea lo que realmente quedó guardado; cada test crea sus propios consorcios y usuarios.
 *
 * <p>Escenario: la administración 1 tiene los consorcios A y A2; la administración 2, el consorcio B.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class IntegrationTestBase {

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected ObjectMapper json;
    @Autowired
    protected EntityManager em;
    @Autowired
    protected TransactionTemplate tx;

    protected Administracion administracion1;
    protected Administracion administracion2;
    protected Consorcio consorcioA;
    protected Consorcio consorcioA2;
    protected Consorcio consorcioB;
    protected Usuario adminA;
    protected Usuario encargadoA;
    protected Usuario propietarioA;
    protected Usuario inquilinoA;
    protected Usuario vecinoA;
    protected Usuario usuarioB;
    protected Usuario adminB;
    /** Unidad de propietarioA e inquilinoA. */
    protected UnidadFuncional unidadA;
    /** Unidad de vecinoA, en el mismo consorcio. */
    protected UnidadFuncional unidadVecino;
    protected Amenity amenityA;

    @BeforeEach
    void crearEscenario() {
        tx.executeWithoutResult(status -> {
            administracion1 = administracion("Administración 1");
            administracion2 = administracion("Administración 2");
            consorcioA = consorcio("A", administracion1);
            consorcioA2 = consorcio("A2", administracion1);
            consorcioB = consorcio("B", administracion2);

            adminA = usuario(RolUsuario.ADMIN, consorcioA);
            encargadoA = usuario(RolUsuario.ENCARGADO, consorcioA);
            propietarioA = usuario(RolUsuario.PROPIETARIO, consorcioA);
            inquilinoA = usuario(RolUsuario.INQUILINO, consorcioA);
            vecinoA = usuario(RolUsuario.PROPIETARIO, consorcioA);
            usuarioB = usuario(RolUsuario.PROPIETARIO, consorcioB);
            adminB = usuario(RolUsuario.ADMIN, consorcioB);

            unidadA = unidad("1A", consorcioA, propietarioA, inquilinoA);
            unidadVecino = unidad("1B", consorcioA, vecinoA, null);

            amenityA = Amenity.builder().nombre("SUM").capacidadMaxima(10)
                    .costo(new BigDecimal("1500.00")).consorcio(consorcioA).build();
            em.persist(amenityA);
        });
    }

    private Administracion administracion(String nombre) {
        Administracion administracion = Administracion.builder().nombre(nombre).build();
        em.persist(administracion);
        return administracion;
    }

    private Consorcio consorcio(String nombre, Administracion administracion) {
        Consorcio consorcio = new Consorcio();
        consorcio.setNombre(nombre);
        consorcio.setAdministracion(administracion);
        em.persist(consorcio);
        return consorcio;
    }

    private Usuario usuario(RolUsuario rol, Consorcio consorcio) {
        Usuario usuario = Usuario.builder().nombre("Nombre").apellido("Apellido")
                .email(UUID.randomUUID() + "@test.com").password("x").rol(rol)
                .consorcios(new HashSet<>(List.of(consorcio))).build();
        em.persist(usuario);
        return usuario;
    }

    private UnidadFuncional unidad(String identificador, Consorcio consorcio, Usuario propietario, Usuario inquilino) {
        UnidadFuncional unidad = UnidadFuncional.builder().identificador(identificador).piso(1)
                .coeficiente(new BigDecimal("0.50000000")).consorcio(consorcio)
                .propietario(propietario).inquilino(inquilino).build();
        em.persist(unidad);
        return unidad;
    }

    /** Carga un gasto ordinario: es lo que después reparte la liquidación del período. */
    protected long cargarGasto(Object periodo, Object monto) throws Exception {
        return data(post(adminA, "/expenses", Map.of("periodo", periodo.toString(), "fecha", LocalDate.now(),
                "descripcion", "Gasto", "monto", monto, "rubro", "OTROS", "tipo", "ORDINARIO"))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    /** Registra dinero recibido de una unidad y devuelve el recibo. */
    protected JsonNode cobrar(UnidadFuncional unidad, Object monto, LocalDate fecha) throws Exception {
        return data(post(adminA, "/collections", Map.of("unidadFuncionalId", unidad.getId(), "monto", monto,
                "fecha", fecha, "medio", "TRANSFERENCIA")).andExpect(status().isCreated()));
    }

    protected ResultActions llamar(Usuario usuario, HttpMethod metodo, String url, Object body) throws Exception {
        MockHttpServletRequestBuilder peticion = request(metodo, "/api/v1" + url)
                .with(user(new UsuarioPrincipal(usuario)));
        if (body != null) {
            peticion.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(peticion);
    }

    protected ResultActions get(Usuario usuario, String url) throws Exception {
        return llamar(usuario, HttpMethod.GET, url, null);
    }

    protected ResultActions post(Usuario usuario, String url, Object body) throws Exception {
        return llamar(usuario, HttpMethod.POST, url, body);
    }

    protected ResultActions put(Usuario usuario, String url, Object body) throws Exception {
        return llamar(usuario, HttpMethod.PUT, url, body);
    }

    protected ResultActions patch(Usuario usuario, String url) throws Exception {
        return llamar(usuario, HttpMethod.PATCH, url, null);
    }

    protected ResultActions delete(Usuario usuario, String url) throws Exception {
        return llamar(usuario, HttpMethod.DELETE, url, null);
    }

    protected JsonNode data(ResultActions resultado) throws Exception {
        return json.readTree(resultado.andReturn().getResponse().getContentAsByteArray()).get("data");
    }
}
