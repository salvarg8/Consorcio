package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.LiquidacionMensualResponseDTO;
import com.consorcio.gestion.dto.LiquidacionResumenDTO;
import com.consorcio.gestion.dto.LiquidacionUnidadResponseDTO;
import com.consorcio.gestion.entity.Consorcio;
import com.consorcio.gestion.entity.LiquidacionMensual;
import com.consorcio.gestion.entity.LiquidacionUnidad;
import com.consorcio.gestion.entity.PagoPendiente;
import com.consorcio.gestion.entity.UnidadFuncional;
import com.consorcio.gestion.enums.EstadoInfraccion;
import com.consorcio.gestion.enums.EstadoLiquidacion;
import com.consorcio.gestion.enums.EstadoPago;
import com.consorcio.gestion.enums.EstadoReserva;
import com.consorcio.gestion.exception.BusinessException;
import com.consorcio.gestion.exception.ResourceNotFoundException;
import com.consorcio.gestion.repository.ConsorcioRepository;
import com.consorcio.gestion.repository.InfraccionRepository;
import com.consorcio.gestion.repository.LiquidacionMensualRepository;
import com.consorcio.gestion.repository.LiquidacionUnidadRepository;
import com.consorcio.gestion.repository.PagoPendienteRepository;
import com.consorcio.gestion.repository.ReservaAmenityRepository;
import com.consorcio.gestion.repository.UnidadFuncionalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LiquidacionServiceImpl implements LiquidacionService {

    private static final int DIA_VENCIMIENTO = 10;
    private static final BigDecimal TOLERANCIA_COEFICIENTES = new BigDecimal("0.000001");

    private final LiquidacionMensualRepository liquidacionMensualRepository;
    private final LiquidacionUnidadRepository liquidacionUnidadRepository;
    private final UnidadFuncionalRepository unidadFuncionalRepository;
    private final InfraccionRepository infraccionRepository;
    private final ReservaAmenityRepository reservaAmenityRepository;
    private final PagoPendienteRepository pagoPendienteRepository;
    private final ConsorcioRepository consorcioRepository;

    @Override
    @Transactional
    public LiquidacionMensualResponseDTO generar(String periodo, BigDecimal gastoComunMes, Long consorcioId) {
        if (liquidacionMensualRepository.findByConsorcioIdAndPeriodo(consorcioId, periodo).isPresent()) {
            throw new BusinessException("Ya existe una liquidación para el período " + periodo + " en este consorcio");
        }

        Consorcio consorcio = consorcioRepository.findById(consorcioId)
                .orElseThrow(() -> new ResourceNotFoundException("Consorcio no encontrado"));
        List<LiquidacionUnidad> detalles = calcular(periodo, gastoComunMes, consorcioId);

        LiquidacionMensual liquidacion = liquidacionMensualRepository.save(LiquidacionMensual.builder()
                .consorcio(consorcio)
                .periodo(periodo)
                .gastoComunMes(gastoComunMes)
                .estado(EstadoLiquidacion.BORRADOR)
                .liquidacionesUnidad(new ArrayList<>())
                .build());
        guardarDetalles(liquidacion, detalles);
        return mapToResponseDTO(liquidacion);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LiquidacionResumenDTO> findAllByConsorcioId(Long consorcioId) {
        return liquidacionMensualRepository.findResumen(consorcioId);
    }

    @Override
    @Transactional
    public LiquidacionMensualResponseDTO recalcular(Long id, BigDecimal gastoComunMes, Long consorcioId) {
        String periodo = getBorrador(id, consorcioId).getPeriodo();
        List<LiquidacionUnidad> detalles = calcular(periodo, gastoComunMes, consorcioId);

        // El borrado vacía el contexto de persistencia: hay que volver a leer la liquidación.
        liquidacionUnidadRepository.deleteFisicoPorLiquidacion(id);
        LiquidacionMensual liquidacion = getBorrador(id, consorcioId);
        liquidacion.setGastoComunMes(gastoComunMes);
        guardarDetalles(liquidacion, detalles);
        return mapToResponseDTO(liquidacion);
    }

    @Override
    @Transactional
    public void anular(Long id, Long consorcioId) {
        getBorrador(id, consorcioId);
        liquidacionUnidadRepository.deleteFisicoPorLiquidacion(id);
        liquidacionMensualRepository.deleteFisico(id);
    }

    @Override
    @Transactional
    public LiquidacionMensualResponseDTO publicar(Long id, Long consorcioId, boolean generarPagosPendientes,
                                                  LocalDate fechaVencimiento) {
        LiquidacionMensual liquidacion = getBorrador(id, consorcioId);
        verificarVigente(liquidacion);

        if (generarPagosPendientes) {
            LocalDate vencimiento = fechaVencimiento != null
                    ? fechaVencimiento
                    : YearMonth.parse(liquidacion.getPeriodo()).plusMonths(1).atDay(DIA_VENCIMIENTO);
            liquidacion.getLiquidacionesUnidad().forEach(detalle -> generarPago(detalle, vencimiento));
        }

        liquidacion.setEstado(EstadoLiquidacion.PUBLICADA);
        liquidacionMensualRepository.save(liquidacion);
        return mapToResponseDTO(liquidacion);
    }

    private LiquidacionMensual getBorrador(Long id, Long consorcioId) {
        LiquidacionMensual liquidacion = liquidacionMensualRepository.findById(id)
                .filter(l -> l.getConsorcio().getId().equals(consorcioId))
                .orElseThrow(() -> new ResourceNotFoundException("Liquidación no encontrada"));
        if (liquidacion.getEstado() == EstadoLiquidacion.PUBLICADA) {
            throw new BusinessException("La liquidación ya está publicada");
        }
        return liquidacion;
    }

    /** Evita publicar un borrador que quedó viejo porque después cambiaron multas, reservas o unidades. */
    private void verificarVigente(LiquidacionMensual liquidacion) {
        Map<Long, BigDecimal> actuales = calcular(
                liquidacion.getPeriodo(), liquidacion.getGastoComunMes(), liquidacion.getConsorcio().getId()).stream()
                .collect(Collectors.toMap(d -> d.getUnidadFuncional().getId(), LiquidacionUnidad::getTotalPagar));
        List<LiquidacionUnidad> guardados = liquidacion.getLiquidacionesUnidad();
        boolean vigente = guardados.size() == actuales.size() && guardados.stream().allMatch(d -> {
            BigDecimal actual = actuales.get(d.getUnidadFuncional().getId());
            return actual != null && actual.compareTo(d.getTotalPagar()) == 0;
        });
        if (!vigente) {
            throw new BusinessException("Hubo cambios en unidades, multas o reservas después de generar el borrador. "
                    + "Recalculalo antes de publicar");
        }
    }

    private void generarPago(LiquidacionUnidad detalle, LocalDate vencimiento) {
        String periodo = detalle.getLiquidacionMensual().getPeriodo();
        Long unidadId = detalle.getUnidadFuncional().getId();
        String concepto = "EXPENSAS " + periodo;
        if (pagoPendienteRepository.existsByUnidadFuncionalIdAndConcepto(unidadId, concepto)) {
            return;
        }
        pagoPendienteRepository.save(PagoPendiente.builder()
                .unidadFuncional(detalle.getUnidadFuncional())
                .concepto(concepto)
                .monto(detalle.getTotalPagar())
                .fechaVencimiento(vencimiento)
                .estado(vencimiento.isBefore(LocalDate.now()) ? EstadoPago.VENCIDO : EstadoPago.PENDIENTE)
                .liquidacionUnidad(detalle)
                .build());

        // Quedan atadas a este pago: se saldan con él y ya no se pueden cobrar aparte.
        YearMonth mes = YearMonth.parse(periodo);
        infraccionRepository.findByUnidadFuncionalIdAndFechaBetweenAndEstado(
                        unidadId, mes.atDay(1), mes.atEndOfMonth(), EstadoInfraccion.PENDIENTE)
                .forEach(infraccion -> infraccion.setLiquidacionUnidad(detalle));
    }

    private void guardarDetalles(LiquidacionMensual liquidacion, List<LiquidacionUnidad> detalles) {
        for (LiquidacionUnidad detalle : detalles) {
            detalle.setLiquidacionMensual(liquidacion);
            liquidacion.getLiquidacionesUnidad().add(liquidacionUnidadRepository.save(detalle));
        }
    }

    private List<LiquidacionUnidad> calcular(String periodo, BigDecimal gastoComunMes, Long consorcioId) {
        List<UnidadFuncional> unidades = unidadFuncionalRepository.findAllByConsorcioIdAndActivaTrue(consorcioId);
        if (unidades.isEmpty()) {
            throw new BusinessException("No hay unidades funcionales activas en el consorcio");
        }

        BigDecimal sumaCoeficientes = unidades.stream()
                .map(UnidadFuncional::getCoeficiente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sumaCoeficientes.subtract(BigDecimal.ONE).abs().compareTo(TOLERANCIA_COEFICIENTES) > 0) {
            throw new BusinessException("La suma de los coeficientes de las unidades activas debe ser 1.00000000");
        }

        YearMonth mes = YearMonth.parse(periodo);
        List<BigDecimal> expensas = Prorrateo.repartir(
                gastoComunMes, unidades.stream().map(UnidadFuncional::getCoeficiente).toList());

        List<LiquidacionUnidad> detalles = new ArrayList<>();
        for (int i = 0; i < unidades.size(); i++) {
            UnidadFuncional unidad = unidades.get(i);
            BigDecimal infracciones = infraccionRepository.sumTotalForUnitInPeriod(
                    unidad.getId(), mes.atDay(1), mes.atEndOfMonth(), EstadoInfraccion.PENDIENTE);
            BigDecimal amenities = reservaAmenityRepository.sumTotalForUnitInPeriod(
                    unidad.getId(), mes.atDay(1), mes.atEndOfMonth(), EstadoReserva.CONFIRMADA);
            detalles.add(LiquidacionUnidad.builder()
                    .unidadFuncional(unidad)
                    .coeficienteAplicado(unidad.getCoeficiente())
                    .expensaBaseCalculada(expensas.get(i))
                    .totalInfraccionesMes(infracciones)
                    .totalAmenitiesMes(amenities)
                    .totalPagar(expensas.get(i).add(infracciones).add(amenities).setScale(2, RoundingMode.HALF_UP))
                    .build());
        }
        return detalles;
    }

    @Override
    @Transactional(readOnly = true)
    public LiquidacionMensualResponseDTO getLiquidacionByPeriodo(String periodo, Long consorcioId) {
        LiquidacionMensual liquidacion = liquidacionMensualRepository.findByConsorcioIdAndPeriodo(consorcioId, periodo)
                .orElseThrow(() -> new ResourceNotFoundException("Liquidación no encontrada para el período " + periodo));
        return mapToResponseDTO(liquidacion);
    }

    private LiquidacionMensualResponseDTO mapToResponseDTO(LiquidacionMensual entity) {
        List<LiquidacionUnidadResponseDTO> detalles = entity.getLiquidacionesUnidad().stream()
                .map(lu -> LiquidacionUnidadResponseDTO.builder()
                        .id(lu.getId())
                        .unidadFuncionalId(lu.getUnidadFuncional().getId())
                        .unidadFuncionalIdentificador(lu.getUnidadFuncional().getIdentificador())
                        .coeficienteAplicado(lu.getCoeficienteAplicado())
                        .expensaBaseCalculada(lu.getExpensaBaseCalculada())
                        .totalInfraccionesMes(lu.getTotalInfraccionesMes())
                        .totalAmenitiesMes(lu.getTotalAmenitiesMes())
                        .totalPagar(lu.getTotalPagar())
                        .createdAt(lu.getCreatedAt())
                        .updatedAt(lu.getUpdatedAt())
                        .build())
                .collect(Collectors.toList());

        return LiquidacionMensualResponseDTO.builder()
                .id(entity.getId())
                .consorcioId(entity.getConsorcio().getId())
                .periodo(entity.getPeriodo())
                .gastoComunMes(entity.getGastoComunMes())
                .estado(entity.getEstado())
                .detalles(detalles)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}