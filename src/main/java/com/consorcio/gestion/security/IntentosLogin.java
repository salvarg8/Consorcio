package com.consorcio.gestion.security;

import com.consorcio.gestion.exception.DemasiadosIntentosException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Bloquea un email por un rato después de varias contraseñas incorrectas seguidas. Cuenta igual para los
 * emails que no existen, para no revelar cuáles están registrados. Vive en memoria: reiniciar lo borra.
 */
@Component
public class IntentosLogin {

    static final int MAXIMO = 5;
    static final Duration BLOQUEO = Duration.ofMinutes(15);
    private static final int EMAILS_RECORDADOS = 10_000;

    private record Fallos(int cantidad, Instant ultimo) {
    }

    private final Clock reloj;

    /** Con tope: probar emails al azar no puede llenar la memoria. Se descarta el que hace más que no falla. */
    private final Map<String, Fallos> fallos = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Fallos> masViejo) {
            return size() > EMAILS_RECORDADOS;
        }
    };

    @Autowired
    public IntentosLogin() {
        this(Clock.systemUTC());
    }

    IntentosLogin(Clock reloj) {
        this.reloj = reloj;
    }

    public synchronized void verificar(String email) {
        if (vigentes(email) >= MAXIMO) {
            throw new DemasiadosIntentosException(
                    "Demasiados intentos fallidos. Probá de nuevo en " + BLOQUEO.toMinutes() + " minutos.");
        }
    }

    public synchronized void registrarFallo(String email) {
        fallos.put(clave(email), new Fallos(vigentes(email) + 1, reloj.instant()));
    }

    public synchronized void olvidar(String email) {
        fallos.remove(clave(email));
    }

    private int vigentes(String email) {
        Fallos previos = fallos.get(clave(email));
        return previos == null || previos.ultimo().plus(BLOQUEO).isBefore(reloj.instant()) ? 0 : previos.cantidad();
    }

    private static String clave(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
