package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.CobroRequestDTO;
import com.consorcio.gestion.dto.CobroResponseDTO;
import com.consorcio.gestion.dto.EstadoCuentaDTO;
import com.consorcio.gestion.dto.MovimientoDTO;
import com.consorcio.gestion.entity.Cobro;
import com.consorcio.gestion.entity.Consorcio;
import com.consorcio.gestion.entity.Imputacion;
import com.consorcio.gestion.entity.PagoPendiente;
import com.consorcio.gestion.entity.TasaMoraAnterior;
import com.consorcio.gestion.entity.UnidadFuncional;
import com.consorcio.gestion.enums.EstadoInfraccion;
import com.consorcio.gestion.enums.EstadoPago;
import com.consorcio.gestion.enums.TipoMovimiento;
import com.consorcio.gestion.exception.BusinessException;
import com.consorcio.gestion.exception.ResourceNotFoundException;
import com.consorcio.gestion.mapper.CobroMapper;
import com.consorcio.gestion.repository.CobroRepository;
import com.consorcio.gestion.repository.ConsorcioRepository;
import com.consorcio.gestion.repository.InfraccionRepository;
import com.consorcio.gestion.repository.PagoPendienteRepository;
import com.consorcio.gestion.repository.TasaMoraAnteriorRepository;
import com.consorcio.gestion.repository.UnidadFuncionalRepository;
import com.consorcio.gestion.security.SecurityService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CuentaCorrienteServiceImpl implements CuentaCorrienteService {

    private final CobroRepository cobroRepository;
    private final PagoPendienteRepository pagoPendienteRepository;
    private final UnidadFuncionalRepository unidadFuncionalRepository;
    private final ConsorcioRepository consorcioRepository;
    private final TasaMoraAnteriorRepository tasaMoraAnteriorRepository;
    private final InfraccionRepository infraccionRepository;
    private final SecurityService securityService;
    private final CobroMapper cobroMapper;

    @Override
    @Transactional
    public void bloquear(Long consorcioId) {
        consorcioRepository.findAndLockById(consorcioId);
    }

    @Override
    @Transactional
    public CobroResponseDTO registrarCobro(CobroRequestDTO request, Long consorcioId) {
        bloquear(consorcioId);
        UnidadFuncional unidad = getUnidad(request.unidadFuncionalId(), consorcioId);

        Cobro cobro = cobroRepository.save(Cobro.builder()
                .consorcio(unidad.getConsorcio())
                .numero(cobroRepository.findUltimoNumero(consorcioId) + 1)
                .unidadFuncional(unidad)
                .fecha(request.fecha())
                .monto(request.monto())
                .disponible(request.monto())
                .medio(request.medio())
                .observaciones(request.observaciones())
                .registradoPor(securityService.getAuthenticatedUser())
                .build());
        pagoPendienteRepository.findImpagosDeUnidad(unidad.getId()).forEach(deuda -> imputar(cobro, deuda, false));
        return cobroMapper.toResponseDTO(cobro);
    }

    @Override
    @Transactional
    public PagoPendiente abrirDeuda(PagoPendiente deuda) {
        deuda.setSaldo(deuda.getMonto());
        PagoPendiente guardada = pagoPendienteRepository.save(deuda);
        if (guardada.getMonto().signum() == 0) {
            saldar(guardada, LocalDate.now());
        }
        cobroRepository.findConSaldoAFavor(guardada.getUnidadFuncional().getId())
                .forEach(cobro -> imputar(cobro, guardada, true));
        return guardada;
    }

    @Override
    @Transactional
    public CobroResponseDTO anularCobro(Long id, String motivo, Long consorcioId) {
        bloquear(consorcioId);
        Cobro cobro = getCobro(id, consorcioId);
        if (cobro.getAnuladoEl() != null) {
            throw new BusinessException("El recibo ya está anulado");
        }
        List<TasaMoraAnterior> tasas = tasaMoraAnteriorRepository.findByConsorcioIdOrderByHastaAscIdAsc(consorcioId);
        cobro.getImputaciones().forEach(imputacion -> {
            PagoPendiente deuda = imputacion.getPagoPendiente();
            // Una deuda cargada con vencimiento viejo usa desde el principio la tasa que regía al cargarla.
            Mora.reponer(deuda, imputacion, tasas.stream()
                    .filter(tasa -> tasa.getCreatedAt().isAfter(deuda.getCreatedAt())).toList());
            reabrir(deuda);
        });
        cobro.setDisponible(BigDecimal.ZERO);
        cobro.setAnuladoEl(LocalDate.now());
        cobro.setMotivoAnulacion(motivo.trim());
        cobro.setAnuladoPor(securityService.getAuthenticatedUser());

        Long unidadId = cobro.getUnidadFuncional().getId();
        List<PagoPendiente> impagos = pagoPendienteRepository.findImpagosDeUnidad(unidadId);
        cobroRepository.findConSaldoAFavor(unidadId)
                .forEach(otro -> impagos.forEach(deuda -> imputar(otro, deuda, true)));
        return cobroMapper.toResponseDTO(cobro);
    }

    private void reabrir(PagoPendiente deuda) {
        if (deuda.getEstado() == EstadoPago.PAGADO) {
            cambiarInfracciones(deuda, EstadoInfraccion.PAGADA, EstadoInfraccion.PENDIENTE);
        }
        deuda.setEstado(LocalDate.now().isAfter(deuda.getFechaVencimiento()) ? EstadoPago.VENCIDO : EstadoPago.PENDIENTE);
        deuda.setFechaPago(null);
    }

    private void imputar(Cobro cobro, PagoPendiente deuda, boolean desdeSaldoAFavor) {
        if (cobro.getDisponible().signum() == 0 || deuda.getEstado() == EstadoPago.PAGADO) {
            return;
        }
        Mora.cerrarAl(deuda, cobro.getFecha());
        BigDecimal interes = deuda.getInteresPendiente().min(cobro.getDisponible());
        BigDecimal capital = deuda.getSaldo().min(cobro.getDisponible().subtract(interes));

        deuda.setInteresPendiente(deuda.getInteresPendiente().subtract(interes));
        deuda.setSaldo(deuda.getSaldo().subtract(capital));
        cobro.setDisponible(cobro.getDisponible().subtract(interes).subtract(capital));
        cobro.getImputaciones().add(Imputacion.builder().cobro(cobro).pagoPendiente(deuda)
                .capital(capital).interes(interes).sinInteresDesde(Mora.desde(deuda))
                .desdeSaldoAFavor(desdeSaldoAFavor).build());

        // Tras anular un cobro puede quedar interés sin capital.
        if (deuda.getSaldo().signum() == 0 && deuda.getInteresPendiente().signum() == 0) {
            saldar(deuda, cobro.getFecha());
        }
    }

    private void saldar(PagoPendiente deuda, LocalDate fecha) {
        deuda.setEstado(EstadoPago.PAGADO);
        deuda.setFechaPago(fecha.atStartOfDay());
        cambiarInfracciones(deuda, EstadoInfraccion.PENDIENTE, EstadoInfraccion.PAGADA);
    }

    /** Las multas que cobra una expensa se pagan, o se vuelven a deber, junto con ella. */
    private void cambiarInfracciones(PagoPendiente deuda, EstadoInfraccion de, EstadoInfraccion a) {
        if (deuda.getLiquidacionUnidad() != null) {
            infraccionRepository.findByLiquidacionUnidadIdAndEstado(deuda.getLiquidacionUnidad().getId(), de)
                    .forEach(infraccion -> infraccion.setEstado(a));
        }
    }

    @Override
    @Transactional
    public void cambiarTasa(Consorcio consorcio, BigDecimal tasa) {
        BigDecimal anterior = consorcio.getInteresMensualMora() != null ? consorcio.getInteresMensualMora() : BigDecimal.ZERO;
        if (anterior.compareTo(tasa) != 0) {
            LocalDate hoy = LocalDate.now();
            pagoPendienteRepository.findImpagosDeConsorcio(consorcio.getId()).forEach(deuda -> Mora.cerrarAl(deuda, hoy));
            tasaMoraAnteriorRepository.save(TasaMoraAnterior.builder().consorcio(consorcio).tasa(anterior).hasta(hoy).build());
        }
        consorcio.setInteresMensualMora(tasa);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> getSaldos(Long consorcioId) {
        LocalDate hoy = LocalDate.now();
        Map<Long, BigDecimal> saldos = new HashMap<>();
        pagoPendienteRepository.findImpagosDeConsorcio(consorcioId).forEach(deuda -> saldos.merge(
                deuda.getUnidadFuncional().getId(), deuda.getSaldo().add(Mora.interesAl(deuda, hoy)), BigDecimal::add));
        cobroRepository.findConSaldoAFavorDeConsorcio(consorcioId).forEach(cobro -> saldos.merge(
                cobro.getUnidadFuncional().getId(), cobro.getDisponible().negate(), BigDecimal::add));
        return saldos;
    }

    @Override
    @Transactional(readOnly = true)
    public EstadoCuentaDTO getEstadoCuenta(Long unidadId, Long consorcioId) {
        UnidadFuncional unidad = getUnidad(unidadId, consorcioId);
        LocalDate hoy = LocalDate.now();
        List<PagoPendiente> deudas = pagoPendienteRepository.findByUnidadFuncionalId(unidadId);
        List<Cobro> cobros = cobroRepository.findByUnidadFuncionalId(unidadId);

        // Capital de cada deuda que se pagó con cobros registrados.
        Map<Long, BigDecimal> cobrado = new HashMap<>();
        List<Renglon> renglones = new ArrayList<>();
        for (Cobro cobro : cobros) {
            if (cobro.getAnuladoEl() != null) {
                renglones.add(new Renglon(cobro.getFecha(), TipoMovimiento.COBRO, "Recibo " + cobro.getNumero() + " (anulado)",
                        cobro.getMonto().negate(), cobro.getId()));
                renglones.add(new Renglon(cobro.getAnuladoEl(), TipoMovimiento.ANULACION,
                        "Anulación del recibo " + cobro.getNumero(), cobro.getMonto(), null));
                continue;
            }
            BigDecimal interes = BigDecimal.ZERO;
            for (Imputacion imputacion : cobro.getImputaciones()) {
                interes = interes.add(imputacion.getInteres());
                cobrado.merge(imputacion.getPagoPendiente().getId(), imputacion.getCapital(), BigDecimal::add);
            }
            if (interes.signum() > 0) {
                renglones.add(new Renglon(cobro.getFecha(), TipoMovimiento.INTERES, "Intereses por mora", interes, null));
            }
            renglones.add(new Renglon(cobro.getFecha(), TipoMovimiento.COBRO, "Recibo " + cobro.getNumero(),
                    cobro.getMonto().negate(), cobro.getId()));
        }

        BigDecimal interesHoy = BigDecimal.ZERO;
        for (PagoPendiente deuda : deudas) {
            LocalDate emision = deuda.getCreatedAt().toLocalDate();
            renglones.add(new Renglon(emision, TipoMovimiento.DEUDA, deuda.getConcepto(), deuda.getMonto(), null));
            interesHoy = interesHoy.add(Mora.interesAl(deuda, hoy));
            // Pagos marcados antes de que existieran los recibos.
            BigDecimal sinRecibo = deuda.getMonto().subtract(deuda.getSaldo())
                    .subtract(cobrado.getOrDefault(deuda.getId(), BigDecimal.ZERO));
            if (sinRecibo.signum() > 0) {
                LocalDate pago = deuda.getFechaPago() != null ? deuda.getFechaPago().toLocalDate() : emision;
                renglones.add(new Renglon(pago, TipoMovimiento.COBRO, "Pago de " + deuda.getConcepto(), sinRecibo.negate(), null));
            }
        }
        if (interesHoy.signum() > 0) {
            renglones.add(new Renglon(hoy, TipoMovimiento.INTERES, "Intereses por mora a hoy", interesHoy, null));
        }
        // Orden estable: en un mismo día, primero lo que se debe y después lo que se paga.
        renglones.sort(Comparator.comparing(Renglon::fecha).thenComparing(Renglon::tipo));

        BigDecimal saldo = BigDecimal.ZERO;
        List<MovimientoDTO> movimientos = new ArrayList<>();
        for (Renglon renglon : renglones) {
            saldo = saldo.add(renglon.importe());
            boolean suma = renglon.importe().signum() >= 0;
            movimientos.add(new MovimientoDTO(movimientos.size() + 1, renglon.fecha(), renglon.tipo(), renglon.concepto(),
                    suma ? renglon.importe() : null, suma ? null : renglon.importe().negate(), saldo, renglon.cobroId()));
        }
        return new EstadoCuentaDTO(unidadId, unidad.getIdentificador(), saldo, interesHoy, movimientos);
    }

    /** Importe positivo: aumenta la deuda. Negativo: la baja. */
    private record Renglon(LocalDate fecha, TipoMovimiento tipo, String concepto, BigDecimal importe, Long cobroId) {
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CobroResponseDTO> findCobros(Long consorcioId, Pageable pageable) {
        return cobroRepository.findByConsorcioId(consorcioId, pageable).map(cobroMapper::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public CobroResponseDTO findCobro(Long id, Long consorcioId) {
        return cobroMapper.toResponseDTO(getCobro(id, consorcioId));
    }

    private Cobro getCobro(Long id, Long consorcioId) {
        return cobroRepository.findByIdAndConsorcioId(id, consorcioId)
                .orElseThrow(() -> new ResourceNotFoundException("Recibo no encontrado en este consorcio"));
    }

    private UnidadFuncional getUnidad(Long id, Long consorcioId) {
        return unidadFuncionalRepository.findConBajasByIdAndConsorcioId(id, consorcioId)
                .orElseThrow(() -> new ResourceNotFoundException("Unidad Funcional no encontrada en este consorcio"));
    }
}
