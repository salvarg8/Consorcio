package com.consorcio.gestion.integration;

import com.consorcio.gestion.entity.Amenity;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReglasReservaIntegrationTest extends IntegrationTestBase {

    /** Día 5 del mes próximo: siempre futuro y con lugar para otra fecha en el mismo mes. */
    private final LocalDate fecha = YearMonth.now().plusMonths(1).atDay(5);

    private void conReglas(Consumer<Amenity> reglas) {
        tx.executeWithoutResult(s -> reglas.accept(em.find(Amenity.class, amenityA.getId())));
    }

    private ResultActions reservar(LocalDate dia, String desde, String hasta) throws Exception {
        return post(propietarioA, "/reservations", Map.of("unidadFuncionalId", unidadA.getId(),
                "amenityId", amenityA.getId(), "fecha", dia, "horaInicio", desde, "horaFin", hasta));
    }

    @Test
    void reservasSimultaneasSoloEntraUna() throws Exception {
        int intentos = 8;
        ExecutorService hilos = Executors.newFixedThreadPool(intentos);
        try {
            Callable<Integer> reserva = () -> reservar(fecha, "10:00", "12:00").andReturn().getResponse().getStatus();
            List<Future<Integer>> resultados = hilos.invokeAll(IntStream.range(0, intentos).mapToObj(i -> reserva).toList());
            int creadas = 0;
            for (Future<Integer> resultado : resultados) {
                if (resultado.get() == 201) {
                    creadas++;
                } else {
                    assertEquals(400, resultado.get());
                }
            }
            assertEquals(1, creadas);
        } finally {
            hilos.shutdownNow();
        }
    }

    @Test
    void reservasContiguasSePermiten() throws Exception {
        reservar(fecha, "10:00", "12:00").andExpect(status().isCreated());
        reservar(fecha, "12:00", "13:00").andExpect(status().isCreated());
        reservar(fecha, "11:59", "12:30").andExpect(status().isBadRequest());
    }

    @Test
    void respetaHorarioYAnticipacion() throws Exception {
        conReglas(a -> {
            a.setHoraApertura(LocalTime.of(9, 0));
            a.setHoraCierre(LocalTime.of(22, 0));
            a.setAnticipacionMaximaDias(60);
        });
        reservar(fecha, "08:30", "10:00").andExpect(status().isBadRequest());
        reservar(fecha, "21:00", "22:30").andExpect(status().isBadRequest());
        reservar(LocalDate.now().plusDays(61), "10:00", "11:00").andExpect(status().isBadRequest());
        reservar(fecha, "09:00", "22:00").andExpect(status().isCreated());
    }

    @Test
    void respetaElCupoMensualYLasCanceladasNoCuentan() throws Exception {
        conReglas(a -> a.setMaxReservasMesPorUnidad(1));
        long id = data(reservar(fecha, "10:00", "11:00").andExpect(status().isCreated())).get("id").asLong();
        reservar(fecha.plusDays(1), "10:00", "11:00").andExpect(status().isBadRequest());
        reservar(fecha.plusMonths(1), "10:00", "11:00").andExpect(status().isCreated());

        patch(propietarioA, "/reservations/" + id + "/cancel").andExpect(status().isOk());
        reservar(fecha.plusDays(1), "10:00", "11:00").andExpect(status().isCreated());
    }

    @Test
    void bloqueaAMorososSiElAmenityLoPide() throws Exception {
        post(adminA, "/payments", Map.of("unidadFuncionalId", unidadA.getId(), "concepto", "Vieja", "monto", 100,
                "fechaVencimiento", LocalDate.now().minusDays(1))).andExpect(status().isCreated());
        reservar(fecha, "10:00", "11:00").andExpect(status().isCreated());
        conReglas(a -> a.setBloqueaMorosos(true));
        reservar(fecha, "12:00", "13:00").andExpect(status().isBadRequest());
    }

    @Test
    void elAmenityPuedeSerGratuitoYLaApiGuardaSusReglas() throws Exception {
        long id = data(post(adminA, "/amenities", Map.of("nombre", "Terraza", "capacidadMaxima", 10, "costo", BigDecimal.ZERO,
                "horaApertura", "09:00", "horaCierre", "21:00", "bloqueaMorosos", true, "maxReservasMesPorUnidad", 2))
                .andExpect(status().isCreated())).get("id").asLong();
        get(adminA, "/amenities/" + id).andExpect(jsonPath("$.data.horaApertura").value("09:00:00"))
                .andExpect(jsonPath("$.data.bloqueaMorosos").value(true))
                .andExpect(jsonPath("$.data.maxReservasMesPorUnidad").value(2));
        put(adminA, "/amenities/" + id, Map.of("nombre", "Terraza", "capacidadMaxima", 10, "costo", 0,
                "horaApertura", "21:00", "horaCierre", "09:00")).andExpect(status().isBadRequest());
    }

    @Test
    void laDisponibilidadMuestraHorariosSinDecirDeQuien() throws Exception {
        reservar(fecha, "10:00", "12:00").andExpect(status().isCreated());
        String url = "/amenities/" + amenityA.getId() + "/availability?desde=" + fecha + "&hasta=";
        get(vecinoA, url + fecha).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].horaInicio").value("10:00:00"))
                .andExpect(jsonPath("$.data[0].unidadFuncionalId").doesNotExist());
        get(vecinoA, url + fecha.plusYears(1)).andExpect(status().isBadRequest());
        get(usuarioB, url + fecha).andExpect(status().isNotFound());
    }
}
