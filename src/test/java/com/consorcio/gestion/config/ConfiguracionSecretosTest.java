package com.consorcio.gestion.config;

import com.consorcio.gestion.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.Environment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Sin secretos configurados la aplicación no debe arrancar. */
class ConfiguracionSecretosTest {

    private static final String SECRETO = "dGVzdC1vbmx5LXRlc3Qtb25seS10ZXN0LW9ubHktdGVzdC1vbmx5LXRlc3Q=";

    private ApplicationContextRunner conPerfil(String perfil) {
        return new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withSystemProperties("spring.profiles.active=" + perfil)
                .withUserConfiguration(JwtService.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "AAAA"})
    void prodNoArrancaConSecretoVacioODebil(String secreto) {
        conPerfil("prod").withSystemProperties("JWT_SECRET=" + secreto)
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void prodArrancaConSecretoValido() {
        conPerfil("prod").withSystemProperties("JWT_SECRET=" + SECRETO)
                .run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void prodNoTieneSecretosPorDefecto() {
        assumeTrue(System.getenv("JWT_SECRET") == null
                && System.getenv("DB_PASSWORD") == null);
        conPerfil("prod").run(context -> assertThat(context).hasFailed());
        new ApplicationContextRunner().withInitializer(new ConfigDataApplicationContextInitializer())
                .withSystemProperties("spring.profiles.active=prod")
                .run(context -> {
                    Environment env = context.getEnvironment();
                    assertThrows(IllegalArgumentException.class, () -> env.getRequiredProperty("jwt.secret"));
                    assertThrows(IllegalArgumentException.class, () -> env.getRequiredProperty("spring.datasource.password"));
                });
    }

    @Test
    void devGeneraUnSecretoValido() {
        assumeTrue(System.getenv("JWT_SECRET") == null);
        conPerfil("dev").run(context -> assertThat(context).hasNotFailed());
    }
}
