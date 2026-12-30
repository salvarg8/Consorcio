package com.consorcio.gestion.integration;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Con orígenes configurados, solo esos pueden llamar a la API desde otro dominio. */
@TestPropertySource(properties = "app.cors.allowed-origins=https://app.test")
class CorsIntegrationTest extends IntegrationTestBase {

    private ResultActions preflight(String origen) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.options("/api/v1/units")
                .header("Origin", origen)
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "authorization,x-consorcio-id"));
    }

    @Test
    void soloPermiteLosOrigenesConfigurados() throws Exception {
        preflight("https://app.test").andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://app.test"));
        preflight("https://otro.test").andExpect(status().isForbidden());
    }
}
