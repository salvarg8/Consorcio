package com.consorcio.gestion.mapper;

import com.consorcio.gestion.dto.InfraccionResponseDTO;
import com.consorcio.gestion.entity.Infraccion;
import org.springframework.stereotype.Component;

@Component
public class InfraccionMapper {

    public InfraccionResponseDTO toResponseDTO(Infraccion entity) {
        if (entity == null) {
            return null;
        }
        return InfraccionResponseDTO.builder()
                .id(entity.getId())
                .unidadFuncionalId(entity.getUnidadFuncional() != null ? entity.getUnidadFuncional().getId() : null)
                .unidadFuncionalIdentificador(entity.getUnidadFuncional() != null ? entity.getUnidadFuncional()
                        .getIdentificador() : null)
                .fecha(entity.getFecha())
                .motivo(entity.getMotivo())
                .descripcion(entity.getDescripcion())
                .montoPenalizacion(entity.getMontoPenalizacion())
                .estado(entity.getEstado())
                .consorcioId(entity.getUnidadFuncional() != null && entity.getUnidadFuncional().getConsorcio() != null ?
                        entity.getUnidadFuncional().getConsorcio().getId() : null)
                .periodoLiquidado(entity.getLiquidacionUnidad() != null
                        ? entity.getLiquidacionUnidad().getLiquidacionMensual().getPeriodo() : null)
                .seSaldaConExpensas(seSaldaConExpensas(entity))
                .build();
    }

    /** Si la liquidación generó un pago, la multa se salda con él y no se puede cambiar a mano. */
    public static boolean seSaldaConExpensas(Infraccion infraccion) {
        return infraccion.getLiquidacionUnidad() != null
                && !Boolean.FALSE.equals(infraccion.getLiquidacionUnidad().getPagoGenerado());
    }
}
