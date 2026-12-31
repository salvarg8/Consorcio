package com.consorcio.gestion.service;

import com.consorcio.gestion.entity.Gasto;
import com.consorcio.gestion.entity.LiquidacionMensual;
import com.consorcio.gestion.entity.LiquidacionUnidad;
import com.consorcio.gestion.entity.PagoPendiente;
import com.consorcio.gestion.entity.UnidadFuncional;
import com.consorcio.gestion.entity.Usuario;
import com.consorcio.gestion.exception.ResourceNotFoundException;
import com.consorcio.gestion.repository.GastoRepository;
import com.consorcio.gestion.repository.InfraccionRepository;
import com.consorcio.gestion.repository.LiquidacionUnidadRepository;
import com.consorcio.gestion.repository.PagoPendienteRepository;
import com.consorcio.gestion.repository.ReservaAmenityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class ExpensaServiceImpl implements ExpensaService {

    private final LiquidacionUnidadRepository liquidacionUnidadRepository;
    private final GastoRepository gastoRepository;
    private final InfraccionRepository infraccionRepository;
    private final ReservaAmenityRepository reservaAmenityRepository;
    private final PagoPendienteRepository pagoPendienteRepository;

    @Override
    @Transactional(readOnly = true)
    public ExpensaPdf getPdf(Long liquidacionUnidadId, Long consorcioId) {
        LiquidacionUnidad detalle = liquidacionUnidadRepository.findPublicada(liquidacionUnidadId, consorcioId)
                .orElseThrow(() -> new ResourceNotFoundException("Expensa no encontrada en este consorcio"));
        return generar(detalle, buscarGastos(detalle.getLiquidacionMensual()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnvioExpensa> prepararEnvios(Long liquidacionId) {
        List<EnvioExpensa> envios = new ArrayList<>();
        List<Gasto> gastos = null;
        for (LiquidacionUnidad detalle : liquidacionUnidadRepository.findByLiquidacionMensualId(liquidacionId)) {
            UnidadFuncional unidad = detalle.getUnidadFuncional();
            List<String> destinatarios = Stream.of(unidad.getPropietario(), unidad.getInquilino())
                    .filter(Objects::nonNull).filter(Usuario::isActivo).map(Usuario::getEmail).distinct().toList();
            if (destinatarios.isEmpty()) {
                continue;
            }
            LiquidacionMensual liquidacion = detalle.getLiquidacionMensual();
            if (gastos == null) {
                gastos = buscarGastos(liquidacion);
            }
            String mes = DocumentoExpensa.mes(liquidacion.getPeriodo());
            String consorcio = liquidacion.getConsorcio().getNombre();
            envios.add(new EnvioExpensa(destinatarios,
                    "Expensas de " + mes + ", unidad " + unidad.getIdentificador() + " - " + consorcio,
                    "Hola:\n\nTe mandamos adjunta la expensa de " + mes + " de la unidad " + unidad.getIdentificador()
                            + " de " + consorcio + ".\n\nTotal del mes: " + DocumentoExpensa.pesos(detalle.getTotalPagar())
                            + "\n\nEl detalle de los gastos y el saldo anterior están en el PDF.\n",
                    generar(detalle, gastos)));
        }
        return envios;
    }

    private List<Gasto> buscarGastos(LiquidacionMensual liquidacion) {
        return gastoRepository.findByConsorcioIdAndPeriodo(liquidacion.getConsorcio().getId(), liquidacion.getPeriodo());
    }

    private ExpensaPdf generar(LiquidacionUnidad detalle, List<Gasto> gastos) {
        LocalDate vencimiento = pagoPendienteRepository.findFirstByLiquidacionUnidadId(detalle.getId())
                .map(PagoPendiente::getFechaVencimiento).orElse(null);
        byte[] contenido = DocumentoExpensa.generar(detalle, gastos,
                infraccionRepository.findByLiquidacionUnidadIdOrderByFecha(detalle.getId()),
                reservaAmenityRepository.findByLiquidacionUnidadIdOrderByFecha(detalle.getId()), vencimiento);
        String unidad = detalle.getUnidadFuncional().getIdentificador().replaceAll("[^\\p{L}\\p{N}]+", "-");
        return new ExpensaPdf("expensas-" + detalle.getLiquidacionMensual().getPeriodo() + "-" + unidad + ".pdf", contenido);
    }
}
