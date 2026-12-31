package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.CobroRequestDTO;
import com.consorcio.gestion.dto.CobroResponseDTO;
import com.consorcio.gestion.dto.EstadoCuentaDTO;
import com.consorcio.gestion.entity.PagoPendiente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.Map;

public interface CuentaCorrienteService {

    /**
     * Hace que los movimientos del consorcio se registren de a uno. Tiene que ser lo primero de la transacción:
     * así lo que se lee después ya incluye lo que guardó quien tenía el turno anterior.
     */
    void bloquear(Long consorcioId);

    /** Registra dinero recibido y lo aplica a la deuda más vieja primero; en cada una, interés y después capital. */
    CobroResponseDTO registrarCobro(CobroRequestDTO request, Long consorcioId);

    /** Guarda una deuda nueva y le aplica el saldo a favor que tenga la unidad. */
    PagoPendiente abrirDeuda(PagoPendiente deuda);

    /** Fija los intereses devengados hasta hoy; se usa antes de cambiar la tasa. */
    void cerrarIntereses(Long consorcioId);

    /** Lo que debe hoy cada unidad, por id; negativo si tiene saldo a favor. Las que están en cero no figuran. */
    Map<Long, BigDecimal> getSaldos(Long consorcioId);

    EstadoCuentaDTO getEstadoCuenta(Long unidadId, Long consorcioId);

    Page<CobroResponseDTO> findCobros(Long consorcioId, Pageable pageable);

    CobroResponseDTO findCobro(Long id, Long consorcioId);
}
