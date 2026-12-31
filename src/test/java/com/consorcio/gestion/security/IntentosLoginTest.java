package com.consorcio.gestion.security;

import com.consorcio.gestion.exception.DemasiadosIntentosException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IntentosLoginTest {

    private Instant ahora = Instant.parse("2026-01-01T10:00:00Z");
    private final IntentosLogin intentos = new IntentosLogin(new Clock() {
        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    });

    private void fallar(int veces) {
        for (int i = 0; i < veces; i++) {
            intentos.registrarFallo("ana@test.com");
        }
    }

    @Test
    void bloqueaAlLlegarAlMaximoYSeLiberaSolo() {
        fallar(IntentosLogin.MAXIMO - 1);
        assertDoesNotThrow(() -> intentos.verificar("ana@test.com"));
        fallar(1);
        assertThrows(DemasiadosIntentosException.class, () -> intentos.verificar(" ANA@test.com"));
        assertDoesNotThrow(() -> intentos.verificar("otra@test.com"));

        ahora = ahora.plus(IntentosLogin.BLOQUEO).plus(Duration.ofSeconds(1));
        assertDoesNotThrow(() -> intentos.verificar("ana@test.com"));
        fallar(1);
        assertDoesNotThrow(() -> intentos.verificar("ana@test.com"));
    }

    @Test
    void ingresarBienReiniciaLaCuenta() {
        fallar(IntentosLogin.MAXIMO - 1);
        intentos.olvidar("ana@test.com");
        fallar(IntentosLogin.MAXIMO - 1);
        assertDoesNotThrow(() -> intentos.verificar("ana@test.com"));
    }
}
