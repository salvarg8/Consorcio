package com.consorcio.gestion.integration;

import com.consorcio.gestion.entity.Usuario;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GastosIntegrationTest extends IntegrationTestBase {

    private static final String PERIODO = "2026-03";

    private Map<String, Object> gasto(Object monto, String tipo) {
        return new HashMap<>(Map.of("periodo", PERIODO, "fecha", LocalDate.of(2026, 3, 5), "descripcion", "Pintura",
                "monto", monto, "rubro", "REPARACIONES", "tipo", tipo));
    }

    private JsonNode crear(Map<String, Object> gasto) throws Exception {
        return data(post(adminA, "/expenses", gasto).andExpect(status().isCreated()));
    }

    private long crearProveedor(String nombre) throws Exception {
        return data(post(adminA, "/providers", Map.of("nombre", nombre, "cuit", "30-71234567-8"))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private ResultActions adjuntar(Usuario usuario, long gasto, String nombre, byte[] contenido) throws Exception {
        return mvc.perform(multipart("/api/v1/expenses/" + gasto + "/receipt")
                .file(new MockMultipartFile("archivo", nombre, MediaType.TEXT_HTML_VALUE, contenido))
                .with(user(usuario.getEmail()).roles(usuario.getRol().name())));
    }

    private static byte[] pdf(int tamanio) {
        byte[] contenido = Arrays.copyOf("%PDF-1.7".getBytes(), tamanio);
        contenido[tamanio - 1] = 7;
        return contenido;
    }

    private String liquidacion(String ruta) {
        return "/liquidaciones" + ruta + "?consorcioId=" + consorcioA.getId();
    }

    @Test
    void laLiquidacionSumaLosGastosYSeparaTipoYPagador() throws Exception {
        crear(gasto("1000.01", "ORDINARIO"));
        crear(gasto(500, "EXTRAORDINARIO"));
        Map<String, Object> fondo = gasto(100, "FONDO_RESERVA");
        fondo.put("pagador", "INQUILINO");
        crear(fondo);

        JsonNode borrador = data(post(adminA, liquidacion("/generar"), Map.of("periodo", PERIODO)).andExpect(status().isCreated()));
        assertEquals(1600.01, borrador.get("gastoComunMes").asDouble());
        double ordinarias = 0;
        double total = 0;
        for (JsonNode detalle : borrador.get("detalles")) {
            ordinarias += detalle.get("totalOrdinarias").asDouble();
            total += detalle.get("totalPagar").asDouble();
            assertEquals(250, detalle.get("totalExtraordinarias").asDouble());
            assertEquals(50, detalle.get("totalFondoReserva").asDouble());
            assertEquals(250, detalle.get("totalPropietario").asDouble());
        }
        assertEquals(1000.01, ordinarias, 0.001);
        assertEquals(1600.01, total, 0.001);
    }

    @Test
    void sinGastosNoSeLiquida() throws Exception {
        post(adminA, liquidacion("/generar"), Map.of("periodo", PERIODO)).andExpect(status().isBadRequest());
    }

    @Test
    void publicadoElMesSusGastosQuedanCerrados() throws Exception {
        long id = crear(gasto(1000, "ORDINARIO")).get("id").asLong();
        long borrador = data(post(adminA, liquidacion("/generar"), Map.of("periodo", PERIODO))).get("id").asLong();

        // Mismo total, otro tipo: el borrador igual quedó viejo.
        put(adminA, "/expenses/" + id, gasto(1000, "EXTRAORDINARIO")).andExpect(status().isOk());
        String publicar = liquidacion("/" + borrador + "/publicar");
        post(adminA, publicar, Map.of("generarPagosPendientes", true)).andExpect(status().isBadRequest());
        put(adminA, liquidacion("/" + borrador), null).andExpect(status().isOk());
        post(adminA, publicar, Map.of("generarPagosPendientes", true)).andExpect(status().isOk());

        post(adminA, "/expenses", gasto(1, "ORDINARIO")).andExpect(status().isBadRequest());
        put(adminA, "/expenses/" + id, gasto(1, "ORDINARIO")).andExpect(status().isBadRequest());
        delete(adminA, "/expenses/" + id).andExpect(status().isBadRequest());
        Map<String, Object> otroMes = gasto(1, "ORDINARIO");
        otroMes.put("periodo", "2026-04");
        long abierto = crear(otroMes).get("id").asLong();
        put(adminA, "/expenses/" + abierto, gasto(1, "ORDINARIO")).andExpect(status().isBadRequest());
        delete(adminA, "/expenses/" + abierto).andExpect(status().isOk());

        get(inquilinoA, "/me/liquidaciones").andExpect(jsonPath("$.data.content[0].totalExtraordinarias").value(500.0));
    }

    @Test
    void elComprobanteSeGuardaSeReemplazaYSeDescarga() throws Exception {
        long id = crear(gasto(1000, "ORDINARIO")).get("id").asLong();
        get(adminA, "/expenses/" + id + "/receipt").andExpect(status().isNotFound());

        adjuntar(adminA, id, "primero.pdf", pdf(10)).andExpect(status().isOk());
        byte[] grande = pdf(300_000);
        adjuntar(adminA, id, "C:\\facturas\\Año 1.pdf", grande).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.comprobanteNombre").value("Año 1.pdf"));
        get(encargadoA, "/expenses/" + id + "/receipt").andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF)).andExpect(content().bytes(grande))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        adjuntar(adminA, id, "pagina.pdf", "<script>".getBytes()).andExpect(status().isBadRequest());
        adjuntar(adminA, id, "enorme.pdf", pdf(5 * 1024 * 1024 + 1)).andExpect(status().isBadRequest());
        adjuntar(encargadoA, id, "x.pdf", pdf(10)).andExpect(status().isForbidden());
        delete(adminA, "/expenses/" + id).andExpect(status().isOk());
    }

    @Test
    void elProveedorDadoDeBajaSigueEnSusGastosPeroNoSePuedeElegir() throws Exception {
        long proveedor = crearProveedor("Ascensores Sur");
        post(adminA, "/providers", Map.of("nombre", "ascensores sur")).andExpect(status().isBadRequest());
        post(adminA, "/providers", Map.of("nombre", "Otro", "cuit", "123")).andExpect(status().isBadRequest());

        Map<String, Object> conProveedor = gasto(1000, "ORDINARIO");
        conProveedor.put("proveedorId", proveedor);
        long id = crear(conProveedor).get("id").asLong();
        delete(adminA, "/providers/" + proveedor).andExpect(status().isOk());

        get(adminA, "/providers").andExpect(jsonPath("$.data.totalElements").value(0));
        get(adminA, "/expenses").andExpect(jsonPath("$.data.content[0].proveedorNombre").value("Ascensores Sur"));
        put(adminA, "/expenses/" + id, conProveedor).andExpect(status().isOk());
        post(adminA, "/expenses", conProveedor).andExpect(status().isNotFound());
        crearProveedor("Ascensores Sur");
    }

    @Test
    void cadaConsorcioVeSoloLoSuyoYLosVecinosNada() throws Exception {
        long gastoAjeno = crear(gasto(1000, "ORDINARIO")).get("id").asLong();
        long proveedorAjeno = crearProveedor("Limpieza Norte");
        for (Usuario usuario : List.of(propietarioA, inquilinoA)) {
            get(usuario, "/expenses").andExpect(status().isForbidden());
            get(usuario, "/providers").andExpect(status().isForbidden());
        }
        post(encargadoA, "/expenses", gasto(1, "ORDINARIO")).andExpect(status().isForbidden());

        tx.executeWithoutResult(s -> em.find(Usuario.class, adminA.getId()).setConsorcios(new HashSet<>(
                List.of(em.find(consorcioA2.getClass(), consorcioA2.getId())))));
        get(adminA, "/expenses").andExpect(jsonPath("$.data.totalElements").value(0));
        put(adminA, "/expenses/" + gastoAjeno, gasto(1, "ORDINARIO")).andExpect(status().isNotFound());
        get(adminA, "/expenses/" + gastoAjeno + "/receipt").andExpect(status().isNotFound());
        Map<String, Object> conProveedorAjeno = gasto(1, "ORDINARIO");
        conProveedorAjeno.put("proveedorId", proveedorAjeno);
        post(adminA, "/expenses", conProveedorAjeno).andExpect(status().isNotFound());
    }

    @Test
    void datosInvalidosDan400() throws Exception {
        for (Map.Entry<String, Object> cambio : Map.<String, Object>of("periodo", "2026-13", "monto", 0,
                "rubro", "INVENTADO", "descripcion", " ").entrySet()) {
            Map<String, Object> invalido = gasto(1, "ORDINARIO");
            invalido.put(cambio.getKey(), cambio.getValue());
            post(adminA, "/expenses", invalido).andExpect(status().isBadRequest());
        }
    }
}
