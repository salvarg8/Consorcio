package com.consorcio.gestion.integration;

import com.consorcio.gestion.entity.Infraccion;
import com.consorcio.gestion.entity.PagoPendiente;
import com.consorcio.gestion.entity.ReservaAmenity;
import com.consorcio.gestion.entity.UnidadFuncional;
import com.consorcio.gestion.entity.Usuario;
import com.consorcio.gestion.enums.EstadoInfraccion;
import com.consorcio.gestion.enums.EstadoPago;
import com.consorcio.gestion.enums.EstadoReserva;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Dentro de un mismo consorcio, cada vecino solo accede a los datos de su unidad. */
class TitularidadUnidadIntegrationTest extends IntegrationTestBase {

    private final LocalDate manana = LocalDate.now().plusDays(1);
    private ReservaAmenity reserva;
    private List<String> recursosDeUnidadA;

    @BeforeEach
    void crearMovimientos() {
        tx.executeWithoutResult(status -> {
            PagoPendiente pago = PagoPendiente.builder().unidadFuncional(unidadA).concepto("Extra")
                    .monto(BigDecimal.TEN).fechaVencimiento(manana).estado(EstadoPago.PENDIENTE).activo(true).build();
            Infraccion infraccion = Infraccion.builder().unidadFuncional(unidadA).fecha(manana).motivo("Ruidos")
                    .montoPenalizacion(BigDecimal.TEN).estado(EstadoInfraccion.PENDIENTE).activo(true).build();
            reserva = ReservaAmenity.builder().unidadFuncional(unidadA).amenity(amenityA).fecha(manana)
                    .horaInicio(LocalTime.of(10, 0)).horaFin(LocalTime.of(12, 0)).estado(EstadoReserva.PENDIENTE)
                    .usuarioCreador(propietarioA).activo(true).build();
            em.persist(pago);
            em.persist(infraccion);
            em.persist(reserva);
            recursosDeUnidadA = List.of("/units/" + unidadA.getId(), "/payments/" + pago.getId(),
                    "/infractions/" + infraccion.getId(), "/reservations/" + reserva.getId());
        });
    }

    private Map<String, Object> reservaPara(UnidadFuncional unidad) {
        return Map.of("unidadFuncionalId", unidad.getId(), "amenityId", amenityA.getId(), "fecha", manana,
                "horaInicio", "15:00", "horaFin", "16:00");
    }

    @Test
    void vecinoRecibe403AlConsultarDatosDeOtraUnidad() throws Exception {
        for (String url : recursosDeUnidadA) {
            get(vecinoA, url).andExpect(status().isForbidden());
        }
    }

    @Test
    void titularesYPersonalAccedenALosDatosDeLaUnidad() throws Exception {
        for (Usuario usuario : List.of(propietarioA, inquilinoA, encargadoA, adminA)) {
            for (String url : recursosDeUnidadA) {
                get(usuario, url).andExpect(status().isOk());
            }
        }
    }

    @Test
    void soloSeReservaParaLaUnidadPropia() throws Exception {
        post(vecinoA, "/reservations", reservaPara(unidadA)).andExpect(status().isForbidden());
        post(inquilinoA, "/reservations", reservaPara(unidadA)).andExpect(status().isCreated());
    }

    @Test
    void soloSeCancelanReservasDeLaUnidadPropia() throws Exception {
        String url = "/reservations/" + reserva.getId() + "/cancel";
        patch(vecinoA, url).andExpect(status().isForbidden());
        patch(inquilinoA, url).andExpect(status().isOk());
    }

    @Test
    void soloElPropietarioDeLaUnidadAsignaInquilino() throws Exception {
        String url = "/units/" + unidadA.getId() + "/assign-tenant/" + vecinoA.getId();
        patch(vecinoA, url).andExpect(status().isForbidden());
        patch(inquilinoA, url).andExpect(status().isForbidden());
        patch(propietarioA, url).andExpect(status().isOk());
    }
}
