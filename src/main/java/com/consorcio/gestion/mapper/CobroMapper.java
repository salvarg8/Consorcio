package com.consorcio.gestion.mapper;

import com.consorcio.gestion.dto.AnulacionDTO;
import com.consorcio.gestion.dto.CobroResponseDTO;
import com.consorcio.gestion.dto.ImputacionDTO;
import com.consorcio.gestion.entity.Cobro;
import com.consorcio.gestion.entity.Usuario;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class CobroMapper {

    public CobroResponseDTO toResponseDTO(Cobro cobro) {
        // Lo que se aplicó más tarde desde el saldo a favor no cambia el recibo ya emitido.
        List<ImputacionDTO> imputaciones = cobro.getImputaciones().stream()
                .filter(imputacion -> !imputacion.isDesdeSaldoAFavor())
                .map(imputacion -> new ImputacionDTO(imputacion.getPagoPendiente().getConcepto(),
                        imputacion.getCapital(), imputacion.getInteres()))
                .toList();
        BigDecimal aplicado = imputaciones.stream()
                .map(imputacion -> imputacion.capital().add(imputacion.interes()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        AnulacionDTO anulacion = cobro.getAnuladoEl() == null ? null
                : new AnulacionDTO(cobro.getAnuladoEl(), cobro.getMotivoAnulacion(), nombre(cobro.getAnuladoPor()));
        return new CobroResponseDTO(cobro.getId(), cobro.getNumero(), cobro.getUnidadFuncional().getId(),
                cobro.getUnidadFuncional().getIdentificador(), cobro.getFecha(), cobro.getMonto(), cobro.getMedio(),
                cobro.getObservaciones(), nombre(cobro.getRegistradoPor()),
                imputaciones, cobro.getMonto().subtract(aplicado), anulacion);
    }

    private String nombre(Usuario usuario) {
        return usuario.getNombre() + " " + usuario.getApellido();
    }
}
