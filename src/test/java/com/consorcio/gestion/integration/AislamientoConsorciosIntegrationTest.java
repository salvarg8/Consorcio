package com.consorcio.gestion.integration;

import com.consorcio.gestion.entity.LiquidacionMensual;
import com.consorcio.gestion.entity.Usuario;
import com.consorcio.gestion.enums.EstadoLiquidacion;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Un usuario de la administración 1 no puede ver ni tocar nada de la administración 2. */
class AislamientoConsorciosIntegrationTest extends IntegrationTestBase {

    private Map<String, Object> consorcio(Long administracionId) {
        return Map.of("nombre", "Nuevo", "direccion", "Calle 1", "ciudad", "CABA", "cuit", "30-1-1",
                "administracionId", administracionId);
    }

    @Test
    void adminSoloListaLosConsorciosDeSuAdministracion() throws Exception {
        get(adminA, "/consorcios").andExpect(status().isOk()).andExpect(jsonPath("$.data[*].id",
                containsInAnyOrder(consorcioA.getId().intValue(), consorcioA2.getId().intValue())));
    }

    @Test
    void adminNoAccedeAConsorcioAjeno() throws Exception {
        String ajeno = "/consorcios/" + consorcioB.getId();
        get(adminA, ajeno).andExpect(status().isNotFound());
        put(adminA, ajeno, consorcio(administracion1.getId())).andExpect(status().isNotFound());
        delete(adminA, ajeno).andExpect(status().isNotFound());
    }

    @Test
    void adminOperaLosConsorciosDeSuAdministracion() throws Exception {
        String propio = "/consorcios/" + consorcioA2.getId();
        get(adminA, propio).andExpect(status().isOk());
        put(adminA, propio, consorcio(administracion1.getId())).andExpect(status().isOk());
        delete(adminA, propio).andExpect(status().isOk());
        get(adminA, propio).andExpect(status().isNotFound());
    }

    @Test
    void adminNoCreaNiMueveConsorciosAOtraAdministracion() throws Exception {
        post(adminA, "/consorcios", consorcio(administracion1.getId())).andExpect(status().isCreated());
        post(adminA, "/consorcios", consorcio(administracion2.getId())).andExpect(status().isForbidden());
        put(adminA, "/consorcios/" + consorcioA.getId(), consorcio(administracion2.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    void liquidacionesDeOtroConsorcioDevuelven403() throws Exception {
        String ajeno = "?consorcioId=" + consorcioB.getId();
        for (Usuario usuario : List.of(adminA, encargadoA)) {
            post(usuario, "/liquidaciones/generar" + ajeno, Map.of("periodo", "2026-01", "gastoComunMes", 1))
                    .andExpect(status().isForbidden());
            get(usuario, "/liquidaciones/2026-01" + ajeno).andExpect(status().isForbidden());
            post(usuario, "/liquidaciones/1/publicar" + ajeno, Map.of("generarPagosPendientes", true))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void encargadoSoloAccedeASuConsorcioAunqueSeaLaMismaAdministracion() throws Exception {
        get(adminA, "/liquidaciones/2026-01?consorcioId=" + consorcioA2.getId()).andExpect(status().isNotFound());
        get(encargadoA, "/liquidaciones/2026-01?consorcioId=" + consorcioA.getId()).andExpect(status().isNotFound());
        get(encargadoA, "/liquidaciones/2026-01?consorcioId=" + consorcioA2.getId()).andExpect(status().isForbidden());
    }

    @Test
    void noSePublicaUnaLiquidacionAjenaDeclarandoElConsorcioPropio() throws Exception {
        Long id = tx.execute(status -> {
            LiquidacionMensual ajena = LiquidacionMensual.builder().consorcio(consorcioB).periodo("2026-01")
                    .gastoComunMes(BigDecimal.ONE).estado(EstadoLiquidacion.BORRADOR).activo(true).build();
            em.persist(ajena);
            return ajena.getId();
        });
        post(adminA, "/liquidaciones/" + id + "/publicar?consorcioId=" + consorcioA.getId(),
                Map.of("generarPagosPendientes", true)).andExpect(status().isNotFound());
    }

    @Test
    void amenityNoSeCreaEnConsorcioAjeno() throws Exception {
        Map<String, Object> amenity = Map.of("nombre", "Pileta", "capacidadMaxima", 5, "costo", 10,
                "consorcioId", consorcioB.getId());
        post(adminA, "/amenities", amenity).andExpect(status().isForbidden());

        post(adminA, "/amenities", Map.of("nombre", "Pileta", "capacidadMaxima", 5, "costo", 10,
                "consorcioId", consorcioA2.getId())).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.consorcioId").value(consorcioA2.getId()));
    }

    @Test
    void noSeAsignanUsuariosDeOtroConsorcio() throws Exception {
        for (String accion : List.of("assign-owner", "assign-tenant")) {
            patch(adminA, "/units/" + unidadA.getId() + "/" + accion + "/" + usuarioB.getId())
                    .andExpect(status().isNotFound());
        }
    }
}
