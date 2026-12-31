package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.CobroRequestDTO;
import com.consorcio.gestion.dto.CobroResponseDTO;
import com.consorcio.gestion.dto.EstadoCuentaDTO;
import com.consorcio.gestion.entity.Consorcio;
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

    /**
     * Anula un cobro mal registrado: las deudas que había cancelado vuelven a deberse, con el interés que habrían
     * generado, y se les aplica el saldo a favor de otros cobros. Los demás recibos no cambian.
     */
    CobroResponseDTO anularCobro(Long id, String motivo, Long consorcioId);

    /** Guarda una deuda nueva y le aplica el saldo a favor que tenga la unidad. */
    PagoPendiente abrirDeuda(PagoPendiente deuda);

    /** Cambia la tasa de mora desde hoy: lo devengado hasta ahora queda calculado con la anterior. */
    void cambiarTasa(Consorcio consorcio, BigDecimal tasa);

    /** Lo que debe hoy cada unidad, por id; negativo si tiene saldo a favor. Las que están en cero no figuran. */
    Map<Long, BigDecimal> getSaldos(Long consorcioId);

    EstadoCuentaDTO getEstadoCuenta(Long unidadId, Long consorcioId);

    Page<CobroResponseDTO> findCobros(Long consorcioId, Pageable pageable);

    CobroResponseDTO findCobro(Long id, Long consorcioId);
}
