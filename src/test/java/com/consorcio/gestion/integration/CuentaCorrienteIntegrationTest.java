package com.consorcio.gestion.integration;

import com.consorcio.gestion.entity.PagoPendiente;
import com.consorcio.gestion.entity.Usuario;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import org.springframework.test.web.servlet.ResultActions;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CuentaCorrienteIntegrationTest extends IntegrationTestBase {

    private final LocalDate hoy = LocalDate.now();

    private long deuda(String concepto, Object monto, LocalDate vencimiento) throws Exception {
        return data(post(adminA, "/payments", Map.of("unidadFuncionalId", unidadA.getId(), "concepto", concepto,
                "monto", monto, "fechaVencimiento", vencimiento)).andExpect(status().isCreated())).get("id").asLong();
    }

    private Map<String, Object> datosConsorcio(String nombre) {
        return new HashMap<>(Map.of("nombre", nombre, "direccion", "Calle 1", "ciudad", "CABA", "cuit", "30-12345678-9"));
    }

    private ResultActions guardarTasa(Object porcentaje) throws Exception {
        Map<String, Object> datos = datosConsorcio("A");
        datos.put("interesMensualMora", porcentaje);
        return put(adminA, "/consorcios/" + consorcioA.getId(), datos);
    }

    private void tasa(Object porcentaje) throws Exception {
        guardarTasa(porcentaje).andExpect(status().isOk());
    }

    /** Pone la tasa como si siempre hubiera sido esa, para que corra desde el vencimiento. */
    private void tasaDesdeSiempre(String porcentaje) {
        tx.executeWithoutResult(s -> em.createQuery("UPDATE Consorcio c SET c.interesMensualMora = " + porcentaje
                + " WHERE c.id = :id").setParameter("id", consorcioA.getId()).executeUpdate());
    }

    private void esperarDeuda(long id, double saldo, double interes, String estado) throws Exception {
        get(adminA, "/payments/" + id).andExpect(jsonPath("$.data.saldo").value(saldo))
                .andExpect(jsonPath("$.data.interes").value(interes)).andExpect(jsonPath("$.data.estado").value(estado));
    }

    private JsonNode cuenta() throws Exception {
        return data(get(adminA, "/units/" + unidadA.getId() + "/account").andExpect(status().isOk()));
    }

    private double saldoCuenta() throws Exception {
        return cuenta().get("saldo").asDouble();
    }

    @Test
    void elPagoCancelaPrimeroLaDeudaMasViejaYEnCadaUnaElInteresAntesQueElCapital() throws Exception {
        tasaDesdeSiempre("3");
        long nueva = deuda("Nueva", 1000, hoy.plusDays(10));
        long vieja = deuda("Vieja", 1000, hoy.minusDays(30));
        esperarDeuda(vieja, 1000, 30, "VENCIDO");
        assertEquals(2030, saldoCuenta());

        JsonNode parcial = cobrar(unidadA, 530, hoy);
        assertEquals(30, parcial.get("imputaciones").get(0).get("interes").asDouble());
        assertEquals(500, parcial.get("imputaciones").get(0).get("capital").asDouble());
        esperarDeuda(vieja, 500, 0, "VENCIDO");
        esperarDeuda(nueva, 1000, 0, "PENDIENTE");

        JsonNode resto = cobrar(unidadA, 700, hoy);
        assertEquals(2, resto.get("imputaciones").size());
        assertEquals(parcial.get("numero").asLong() + 1, resto.get("numero").asLong());
        esperarDeuda(vieja, 0, 0, "PAGADO");
        esperarDeuda(nueva, 800, 0, "PENDIENTE");
        assertEquals(800, saldoCuenta());
    }

    @Test
    void elInteresCorreHastaLaFechaDelPagoYSobreElSaldo() throws Exception {
        tasaDesdeSiempre("3");
        long id = deuda("Expensa", 1000, hoy.minusDays(30));
        cobrar(unidadA, 510, hoy.minusDays(20));
        // 10 días sobre 1000 (pagados) y 20 días sobre los 500 que quedaron.
        esperarDeuda(id, 500, 10, "VENCIDO");
        assertEquals(510, saldoCuenta());
    }

    @Test
    void cambiarLaTasaNoEsRetroactivo() throws Exception {
        long id = deuda("Expensa", 1000, hoy.minusDays(30));
        tasa(5);
        esperarDeuda(id, 1000, 0, "VENCIDO");

        tasaDesdeSiempre("6");
        tx.executeWithoutResult(s -> em.find(PagoPendiente.class, id).setInteresDesde(hoy.minusDays(10)));
        tasa(0);
        esperarDeuda(id, 1000, 20, "VENCIDO");
        // Editar otro dato no toca la tasa.
        tasa(4);
        put(adminA, "/consorcios/" + consorcioA.getId(), datosConsorcio("Otro nombre"))
                .andExpect(jsonPath("$.data.interesMensualMora").value(4.0));
        guardarTasa(-1).andExpect(status().isBadRequest());
    }

    @Test
    void loPagadoDeMasSeDescuentaDeLaProximaExpensa() throws Exception {
        deuda("Vieja", 100, hoy);
        JsonNode recibo = cobrar(unidadA, 700, hoy);
        assertEquals(600, recibo.get("aFavor").asDouble());
        assertEquals(-600, saldoCuenta());

        post(adminA, "/infractions", Map.of("unidadFuncionalId", unidadA.getId(), "fecha", hoy, "motivo", "Ruidos",
                "montoPenalizacion", 50)).andExpect(status().isCreated());
        String periodo = hoy.toString().substring(0, 7);
        cargarGasto(periodo, 1000);
        String consorcio = "?consorcioId=" + consorcioA.getId();
        long id = data(post(adminA, "/liquidaciones/generar" + consorcio, Map.of("periodo", periodo))).get("id").asLong();
        post(adminA, "/liquidaciones/" + id + "/publicar" + consorcio, Map.of("generarPagosPendientes", true,
                "fechaVencimiento", hoy.plusDays(10))).andExpect(status().isOk());

        get(propietarioA, "/me/liquidaciones").andExpect(jsonPath("$.data.content[0].saldoAnterior").value(-600.0))
                .andExpect(jsonPath("$.data.content[0].totalPagar").value(550.0));
        assertEquals(-50, saldoCuenta());
        get(propietarioA, "/me/infractions").andExpect(jsonPath("$.data.content[0].estado").value("PAGADA"));
        // El recibo ya emitido no cambia.
        get(adminA, "/collections/" + recibo.get("id").asLong()).andExpect(jsonPath("$.data.aFavor").value(600.0))
                .andExpect(jsonPath("$.data.imputaciones.length()").value(1));
    }

    @Test
    void elEstadoDeCuentaCierraConLosSaldosTambienConPagosAnterioresALosRecibos() throws Exception {
        tasaDesdeSiempre("3");
        long anterior = deuda("Anterior", 400, hoy.minusDays(60));
        tx.executeWithoutResult(s -> em.createQuery("UPDATE PagoPendiente p SET p.saldo = null, p.interesPendiente = null, "
                + "p.estado = EstadoPago.PAGADO, p.fechaPago = :fecha WHERE p.id = :id")
                .setParameter("fecha", hoy.minusDays(61).atStartOfDay()).setParameter("id", anterior).executeUpdate());
        deuda("Expensa", 1000, hoy.minusDays(10));
        cobrar(unidadA, 210, hoy);

        JsonNode cuenta = cuenta();
        JsonNode movimientos = cuenta.get("movimientos");
        assertEquals(800, cuenta.get("saldo").asDouble());
        assertEquals(800, movimientos.get(movimientos.size() - 1).get("saldo").asDouble());
        assertEquals(5, movimientos.size());
    }

    @Test
    void cobrosSimultaneosNoSePierdenNiRepitenNumero() throws Exception {
        long id = deuda("Expensa", 1000, hoy);
        ExecutorService hilos = Executors.newFixedThreadPool(8);
        try {
            List<Callable<JsonNode>> tareas = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                tareas.add(() -> cobrar(unidadA, 100, hoy));
            }
            List<Long> numeros = new ArrayList<>();
            for (Future<JsonNode> resultado : hilos.invokeAll(tareas)) {
                numeros.add(resultado.get().get("numero").asLong());
            }
            assertEquals(8, numeros.stream().distinct().count());
        } finally {
            hilos.shutdown();
        }
        esperarDeuda(id, 200, 0, "PENDIENTE");
    }

    @Test
    void cadaVecinoVeSoloSuCuentaYSusRecibos() throws Exception {
        deuda("Expensa", 1000, hoy);
        long recibo = cobrar(unidadA, 100, hoy).get("id").asLong();
        for (Usuario usuario : List.of(propietarioA, inquilinoA)) {
            get(usuario, "/units/" + unidadA.getId() + "/account").andExpect(status().isOk());
            get(usuario, "/collections/" + recibo).andExpect(status().isOk());
            get(usuario, "/collections").andExpect(status().isForbidden());
        }
        for (Usuario ajeno : List.of(vecinoA, usuarioB)) {
            get(ajeno, "/units/" + unidadA.getId() + "/account").andExpect(status().isForbidden());
            get(ajeno, "/collections/" + recibo).andExpect(status().isForbidden());
        }
        Map<String, Object> cobro = new HashMap<>(Map.of("unidadFuncionalId", unidadA.getId(), "monto", 1,
                "fecha", hoy, "medio", "EFECTIVO"));
        post(propietarioA, "/collections", cobro).andExpect(status().isForbidden());
        cobro.put("fecha", hoy.plusDays(1));
        post(adminA, "/collections", cobro).andExpect(status().isBadRequest());
    }

    private JsonNode anular(JsonNode recibo) throws Exception {
        return data(post(adminA, "/collections/" + recibo.get("id").asLong() + "/void", Map.of("motivo", "Error de carga"))
                .andExpect(status().isOk()));
    }

    @Test
    void anularUnCobroDejaLaDeudaComoSiNuncaSeHubieraRegistrado() throws Exception {
        tasaDesdeSiempre("3");
        long id = deuda("Expensa", 1000, hoy.minusDays(30));
        long otra = deuda("Otra", 100, hoy.plusDays(5));
        JsonNode recibo = cobrar(unidadA, 1200, hoy.minusDays(20));
        esperarDeuda(id, 0, 0, "PAGADO");
        assertEquals(-90, saldoCuenta());

        JsonNode anulado = anular(recibo);
        assertEquals("Error de carga", anulado.get("anulacion").get("motivo").asText());
        assertEquals(2, anulado.get("imputaciones").size());
        esperarDeuda(id, 1000, 30, "VENCIDO");
        esperarDeuda(otra, 100, 0, "PENDIENTE");
        get(adminA, "/payments/" + id).andExpect(jsonPath("$.data.fechaPago").value(nullValue()));
        JsonNode cuenta = cuenta();
        assertEquals(1130, cuenta.get("saldo").asDouble());
        assertEquals(5, cuenta.get("movimientos").size());

        post(adminA, "/collections/" + recibo.get("id").asLong() + "/void", Map.of("motivo", "Otra vez"))
                .andExpect(status().isBadRequest());
        // El número no se reutiliza.
        assertEquals(recibo.get("numero").asLong() + 1, cobrar(unidadA, 1130, hoy).get("numero").asLong());
        assertEquals(0, saldoCuenta());
    }

    @Test
    void anularUsaLaTasaQueRegiaEnCadaMomento() throws Exception {
        tasaDesdeSiempre("6");
        long id = deuda("Expensa", 1000, hoy.minusDays(30));
        JsonNode recibo = cobrar(unidadA, 1000, hoy.minusDays(30));
        // La tasa bajó del 6 % al 3 % hace 10 días, con la deuda ya pagada.
        tasa(3);
        tx.executeWithoutResult(s -> em.createQuery("UPDATE TasaMoraAnterior t SET t.hasta = :hasta")
                .setParameter("hasta", hoy.minusDays(10)).executeUpdate());
        anular(recibo);
        esperarDeuda(id, 1000, 50, "VENCIDO");
        assertEquals(1050, saldoCuenta());
    }

    @Test
    void anularIgnoraLosCambiosDeTasaAnterioresALaDeuda() throws Exception {
        tasa(6);
        long conRecibo = deuda("Con recibo", 1000, hoy.minusDays(30));
        JsonNode recibo = cobrar(unidadA, 500, hoy.minusDays(30));
        anular(recibo);
        esperarDeuda(conRecibo, 1000, 60, "VENCIDO");
        assertEquals(1060, saldoCuenta());
    }

    @Test
    void anularRespetaLosOtrosRecibosYUsaSuSaldoAFavor() throws Exception {
        tasaDesdeSiempre("3");
        long id = deuda("Expensa", 1000, hoy.minusDays(30));
        JsonNode soloInteres = cobrar(unidadA, 30, hoy);
        JsonNode capital = cobrar(unidadA, 1010, hoy);
        esperarDeuda(id, 0, 0, "PAGADO");

        // Vuelven 30 de interés: 10 los cubre el saldo a favor del segundo recibo y 20 quedan sin capital.
        anular(soloInteres);
        esperarDeuda(id, 0, 20, "VENCIDO");
        assertEquals(20, saldoCuenta());
        get(adminA, "/collections/" + capital.get("id").asLong()).andExpect(jsonPath("$.data.aFavor").value(10.0))
                .andExpect(jsonPath("$.data.anulacion").value(nullValue()));

        cobrar(unidadA, 5, hoy);
        esperarDeuda(id, 0, 15, "VENCIDO");
        cobrar(unidadA, 15, hoy);
        esperarDeuda(id, 0, 0, "PAGADO");
        assertEquals(0, saldoCuenta());
    }

    @Test
    void anularVuelveADejarPendienteLaMultaDeLaExpensa() throws Exception {
        post(adminA, "/infractions", Map.of("unidadFuncionalId", unidadA.getId(), "fecha", hoy, "motivo", "Ruidos",
                "montoPenalizacion", 50)).andExpect(status().isCreated());
        String periodo = hoy.toString().substring(0, 7);
        cargarGasto(periodo, 1000);
        String consorcio = "?consorcioId=" + consorcioA.getId();
        long id = data(post(adminA, "/liquidaciones/generar" + consorcio, Map.of("periodo", periodo))).get("id").asLong();
        post(adminA, "/liquidaciones/" + id + "/publicar" + consorcio, Map.of("generarPagosPendientes", true,
                "fechaVencimiento", hoy.plusDays(10))).andExpect(status().isOk());
        double total = saldoCuenta();
        JsonNode recibo = cobrar(unidadA, total, hoy);
        get(propietarioA, "/me/infractions").andExpect(jsonPath("$.data.content[0].estado").value("PAGADA"));
        anular(recibo);
        get(propietarioA, "/me/infractions").andExpect(jsonPath("$.data.content[0].estado").value("PENDIENTE"));
        assertEquals(total, saldoCuenta());
    }

    @Test
    void soloLaAdministracionDelConsorcioAnulaYConMotivo() throws Exception {
        deuda("Expensa", 1000, hoy);
        String url = "/collections/" + cobrar(unidadA, 100, hoy).get("id").asLong() + "/void";
        Map<String, Object> motivo = Map.of("motivo", "Error");
        for (Usuario usuario : List.of(encargadoA, propietarioA, inquilinoA)) {
            post(usuario, url, motivo).andExpect(status().isForbidden());
        }
        post(adminB, url, motivo).andExpect(status().isNotFound());
        post(adminA, url, Map.of("motivo", " ")).andExpect(status().isBadRequest());
        assertEquals(900, saldoCuenta());
    }

    @Test
    void unaUnidadDadaDeBajaTodaviaPuedePagar() throws Exception {
        long id = deuda("Expensa", 1000, hoy);
        delete(adminA, "/units/" + unidadA.getId()).andExpect(status().isOk());
        assertTrue(cobrar(unidadA, 1000, hoy).get("id").asLong() > 0);
        esperarDeuda(id, 0, 0, "PAGADO");
    }
}
