package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.LiquidacionMensualResponseDTO;
import com.consorcio.gestion.dto.LiquidacionResumenDTO;
import com.consorcio.gestion.dto.LiquidacionUnidadResponseDTO;
import com.consorcio.gestion.entity.Consorcio;
import com.consorcio.gestion.entity.Gasto;
import com.consorcio.gestion.entity.Infraccion;
import com.consorcio.gestion.entity.LiquidacionMensual;
import com.consorcio.gestion.entity.LiquidacionUnidad;
import com.consorcio.gestion.entity.PagoPendiente;
import com.consorcio.gestion.entity.ReservaAmenity;
import com.consorcio.gestion.entity.UnidadFuncional;
import com.consorcio.gestion.enums.EstadoLiquidacion;
import com.consorcio.gestion.enums.EstadoPago;
import com.consorcio.gestion.enums.PagadorGasto;
import com.consorcio.gestion.enums.TipoGasto;
import com.consorcio.gestion.exception.BusinessException;
import com.consorcio.gestion.exception.ResourceNotFoundException;
import com.consorcio.gestion.repository.ConsorcioRepository;
import com.consorcio.gestion.repository.GastoRepository;
import com.consorcio.gestion.repository.InfraccionRepository;
import com.consorcio.gestion.repository.LiquidacionMensualRepository;
import com.consorcio.gestion.repository.LiquidacionUnidadRepository;
import com.consorcio.gestion.repository.PagoPendienteRepository;
import com.consorcio.gestion.repository.ReservaAmenityRepository;
import com.consorcio.gestion.repository.UnidadFuncionalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LiquidacionServiceImpl implements LiquidacionService {

    private static final int DIA_VENCIMIENTO = 10;
    private static final BigDecimal TOLERANCIA_COEFICIENTES = new BigDecimal("0.000001");

    /** Multas y reservas que todavía no se cobraron, agrupadas por id de unidad. */
    private record Cargos(Map<Long, List<Infraccion>> infracciones, Map<Long, List<ReservaAmenity>> reservas) {

        List<Infraccion> infraccionesDe(UnidadFuncional unidad) {
            return infracciones.getOrDefault(unidad.getId(), List.of());
        }

        List<ReservaAmenity> reservasDe(UnidadFuncional unidad) {
            return reservas.getOrDefault(unidad.getId(), List.of());
        }
    }

    private static final List<Function<LiquidacionUnidad, BigDecimal>> IMPORTES = List.of(
            LiquidacionUnidad::getTotalPagar, LiquidacionUnidad::getTotalOrdinarias, LiquidacionUnidad::getTotalExtraordinarias,
            LiquidacionUnidad::getTotalFondoReserva, LiquidacionUnidad::getTotalPropietario);

    private final LiquidacionMensualRepository liquidacionMensualRepository;
    private final LiquidacionUnidadRepository liquidacionUnidadRepository;
    private final UnidadFuncionalRepository unidadFuncionalRepository;
    private final GastoRepository gastoRepository;
    private final InfraccionRepository infraccionRepository;
    private final ReservaAmenityRepository reservaAmenityRepository;
    private final PagoPendienteRepository pagoPendienteRepository;
    private final ConsorcioRepository consorcioRepository;
    private final CuentaCorrienteService cuentaCorrienteService;
    private final ApplicationEventPublisher eventos;

    @Override
    @Transactional
    public LiquidacionMensualResponseDTO generar(String periodo, Long consorcioId) {
        if (liquidacionMensualRepository.findByConsorcioIdAndPeriodo(consorcioId, periodo).isPresent()) {
            throw new BusinessException("Ya existe una liquidación para el período " + periodo + " en este consorcio");
        }

        Consorcio consorcio = consorcioRepository.findById(consorcioId)
                .orElseThrow(() -> new ResourceNotFoundException("Consorcio no encontrado"));
        List<Gasto> gastos = buscarGastos(periodo, consorcioId);
        List<LiquidacionUnidad> detalles = calcular(gastos, consorcioId, buscarCargos(periodo, consorcioId));

        LiquidacionMensual liquidacion = liquidacionMensualRepository.save(LiquidacionMensual.builder()
                .consorcio(consorcio)
                .periodo(periodo)
                .gastoComunMes(sumar(gastos, Gasto::getMonto))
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
    public LiquidacionMensualResponseDTO recalcular(Long id, Long consorcioId) {
        String periodo = getBorrador(id, consorcioId).getPeriodo();
        List<Gasto> gastos = buscarGastos(periodo, consorcioId);
        List<LiquidacionUnidad> detalles = calcular(gastos, consorcioId, buscarCargos(periodo, consorcioId));

        // El borrado vacía el contexto de persistencia: hay que volver a leer la liquidación.
        liquidacionUnidadRepository.deleteFisicoPorLiquidacion(id);
        LiquidacionMensual liquidacion = getBorrador(id, consorcioId);
        liquidacion.setGastoComunMes(sumar(gastos, Gasto::getMonto));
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
        cuentaCorrienteService.bloquear(consorcioId);
        LiquidacionMensual liquidacion = getBorrador(id, consorcioId);
        Cargos cargos = buscarCargos(liquidacion.getPeriodo(), consorcioId);
        verificarVigente(liquidacion, cargos);

        LocalDate vencimiento = fechaVencimiento != null
                ? fechaVencimiento
                : YearMonth.parse(liquidacion.getPeriodo()).plusMonths(1).atDay(DIA_VENCIMIENTO);
        completarSaldoAnterior(liquidacion.getLiquidacionesUnidad(), consorcioId);
        for (LiquidacionUnidad detalle : liquidacion.getLiquidacionesUnidad()) {
            // Quedan vinculadas a este detalle: así ninguna liquidación posterior las vuelve a cobrar.
            cargos.infraccionesDe(detalle.getUnidadFuncional()).forEach(infraccion -> infraccion.setLiquidacionUnidad(detalle));
            cargos.reservasDe(detalle.getUnidadFuncional()).forEach(reserva -> reserva.setLiquidacionUnidad(detalle));
            // Va después del vínculo: si el saldo a favor cubre todo, las multas se saldan en el momento.
            detalle.setPagoGenerado(generarPagosPendientes && generarPago(detalle, vencimiento));
        }
        liquidacion.setCargosVinculados(true);

        liquidacion.setEstado(EstadoLiquidacion.PUBLICADA);
        liquidacionMensualRepository.save(liquidacion);
        eventos.publishEvent(new LiquidacionPublicada(id));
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

    /** Evita publicar un borrador que quedó viejo porque después cambiaron gastos, multas, reservas o unidades. */
    private void verificarVigente(LiquidacionMensual liquidacion, Cargos cargos) {
        Long consorcioId = liquidacion.getConsorcio().getId();
        Map<Long, LiquidacionUnidad> actuales = calcular(
                buscarGastos(liquidacion.getPeriodo(), consorcioId), consorcioId, cargos).stream()
                .collect(Collectors.toMap(d -> d.getUnidadFuncional().getId(), Function.identity()));
        List<LiquidacionUnidad> guardados = liquidacion.getLiquidacionesUnidad();
        boolean vigente = guardados.size() == actuales.size() && guardados.stream().allMatch(d -> {
            LiquidacionUnidad actual = actuales.get(d.getUnidadFuncional().getId());
            return actual != null && IMPORTES.stream().allMatch(importe -> iguales(importe.apply(actual), importe.apply(d)));
        });
        if (!vigente) {
            throw new BusinessException("Hubo cambios en gastos, unidades, multas o reservas después de generar el borrador. "
                    + "Recalculalo antes de publicar");
        }
    }

    private static boolean iguales(BigDecimal a, BigDecimal b) {
        return a != null && b != null && a.compareTo(b) == 0;
    }

    /** Devuelve false si la unidad ya tenía un pago de esas expensas. */
    private boolean generarPago(LiquidacionUnidad detalle, LocalDate vencimiento) {
        String periodo = detalle.getLiquidacionMensual().getPeriodo();
        Long unidadId = detalle.getUnidadFuncional().getId();
        String concepto = "EXPENSAS " + periodo;
        if (pagoPendienteRepository.existsByUnidadFuncionalIdAndConcepto(unidadId, concepto)) {
            return false;
        }
        cuentaCorrienteService.abrirDeuda(PagoPendiente.builder()
                .unidadFuncional(detalle.getUnidadFuncional())
                .concepto(concepto)
                .monto(detalle.getTotalPagar())
                .fechaVencimiento(vencimiento)
                .estado(vencimiento.isBefore(LocalDate.now()) ? EstadoPago.VENCIDO : EstadoPago.PENDIENTE)
                .liquidacionUnidad(detalle)
                .build());
        return true;
    }

    /**
     * Cargos sin cobrar del período, más los de meses anteriores que se cargaron después de publicarlos.
     * Los de un mes que todavía no se publicó quedan para su propia liquidación.
     */
    private Cargos buscarCargos(String periodo, Long consorcioId) {
        Set<String> periodos = new HashSet<>(liquidacionMensualRepository.findPeriodosConCargosVinculados(consorcioId));
        periodos.add(periodo);
        LocalDate hasta = YearMonth.parse(periodo).atEndOfMonth();
        return new Cargos(
                agrupar(infraccionRepository.findSinLiquidar(consorcioId, hasta), periodos,
                        Infraccion::getFecha, Infraccion::getUnidadFuncional),
                agrupar(reservaAmenityRepository.findSinLiquidar(consorcioId, hasta), periodos,
                        ReservaAmenity::getFecha, ReservaAmenity::getUnidadFuncional));
    }

    private static <T> Map<Long, List<T>> agrupar(List<T> cargos, Set<String> periodos,
                                                  Function<T, LocalDate> fecha, Function<T, UnidadFuncional> unidad) {
        return cargos.stream()
                .filter(cargo -> periodos.contains(YearMonth.from(fecha.apply(cargo)).toString()))
                .collect(Collectors.groupingBy(cargo -> unidad.apply(cargo).getId()));
    }

    private static <T> BigDecimal sumar(List<T> cargos, Function<T, BigDecimal> monto) {
        return cargos.stream().map(monto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void guardarDetalles(LiquidacionMensual liquidacion, List<LiquidacionUnidad> detalles) {
        for (LiquidacionUnidad detalle : detalles) {
            detalle.setLiquidacionMensual(liquidacion);
            liquidacion.getLiquidacionesUnidad().add(liquidacionUnidadRepository.save(detalle));
        }
    }

    private List<Gasto> buscarGastos(String periodo, Long consorcioId) {
        List<Gasto> gastos = gastoRepository.findByConsorcioIdAndPeriodo(consorcioId, periodo);
        if (gastos.isEmpty()) {
            throw new BusinessException("No hay gastos cargados en " + periodo + ". Cargalos antes de liquidar");
        }
        return gastos;
    }

    private List<LiquidacionUnidad> calcular(List<Gasto> gastos, Long consorcioId, Cargos cargos) {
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

        List<LiquidacionUnidad> detalles = unidades.stream()
                .map(unidad -> LiquidacionUnidad.builder()
                        .unidadFuncional(unidad)
                        .coeficienteAplicado(unidad.getCoeficiente())
                        .totalOrdinarias(BigDecimal.ZERO)
                        .totalExtraordinarias(BigDecimal.ZERO)
                        .totalFondoReserva(BigDecimal.ZERO)
                        .totalPropietario(BigDecimal.ZERO)
                        .build())
                .toList();
        repartir(gastos, detalles);

        for (LiquidacionUnidad detalle : detalles) {
            UnidadFuncional unidad = detalle.getUnidadFuncional();
            BigDecimal expensa = detalle.getTotalOrdinarias().add(detalle.getTotalExtraordinarias())
                    .add(detalle.getTotalFondoReserva());
            BigDecimal infracciones = sumar(cargos.infraccionesDe(unidad), Infraccion::getMontoPenalizacion);
            BigDecimal amenities = sumar(cargos.reservasDe(unidad), reserva -> reserva.getAmenity().getCosto());
            detalle.setExpensaBaseCalculada(expensa);
            detalle.setTotalInfraccionesMes(infracciones);
            detalle.setTotalAmenitiesMes(amenities);
            detalle.setTotalPagar(expensa.add(infracciones).add(amenities).setScale(2, RoundingMode.HALF_UP));
        }
        completarSaldoAnterior(detalles, consorcioId);
        return detalles;
    }

    private void completarSaldoAnterior(List<LiquidacionUnidad> detalles, Long consorcioId) {
        Map<Long, BigDecimal> saldos = cuentaCorrienteService.getSaldos(consorcioId);
        detalles.forEach(detalle -> detalle.setSaldoAnterior(
                saldos.getOrDefault(detalle.getUnidadFuncional().getId(), BigDecimal.ZERO)));
    }

    /** Prorratea por separado cada combinación de tipo y pagador, para que todos los subtotales cierren en centavos. */
    private static void repartir(List<Gasto> gastos, List<LiquidacionUnidad> detalles) {
        List<BigDecimal> coeficientes = detalles.stream().map(LiquidacionUnidad::getCoeficienteAplicado).toList();
        for (TipoGasto tipo : TipoGasto.values()) {
            for (PagadorGasto pagador : PagadorGasto.values()) {
                BigDecimal total = sumar(gastos.stream()
                        .filter(gasto -> gasto.getTipo() == tipo && gasto.getPagador() == pagador).toList(), Gasto::getMonto);
                List<BigDecimal> partes = Prorrateo.repartir(total, coeficientes);
                for (int i = 0; i < detalles.size(); i++) {
                    acumular(detalles.get(i), tipo, pagador, partes.get(i));
                }
            }
        }
    }

    private static void acumular(LiquidacionUnidad detalle, TipoGasto tipo, PagadorGasto pagador, BigDecimal parte) {
        switch (tipo) {
            case ORDINARIO -> detalle.setTotalOrdinarias(detalle.getTotalOrdinarias().add(parte));
            case EXTRAORDINARIO -> detalle.setTotalExtraordinarias(detalle.getTotalExtraordinarias().add(parte));
            case FONDO_RESERVA -> detalle.setTotalFondoReserva(detalle.getTotalFondoReserva().add(parte));
            default -> throw new IllegalStateException("Tipo de gasto sin reparto: " + tipo);
        }
        if (pagador == PagadorGasto.PROPIETARIO) {
            detalle.setTotalPropietario(detalle.getTotalPropietario().add(parte));
        }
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
                        .totalOrdinarias(lu.getTotalOrdinarias())
                        .totalExtraordinarias(lu.getTotalExtraordinarias())
                        .totalFondoReserva(lu.getTotalFondoReserva())
                        .totalPropietario(lu.getTotalPropietario())
                        .totalInfraccionesMes(lu.getTotalInfraccionesMes())
                        .totalAmenitiesMes(lu.getTotalAmenitiesMes())
                        .totalPagar(lu.getTotalPagar())
                        .saldoAnterior(lu.getSaldoAnterior())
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