package com.consorcio.gestion.mapper;

import com.consorcio.gestion.dto.GastoRequestDTO;
import com.consorcio.gestion.dto.GastoResponseDTO;
import com.consorcio.gestion.entity.Gasto;
import com.consorcio.gestion.entity.Proveedor;
import com.consorcio.gestion.enums.PagadorGasto;
import com.consorcio.gestion.enums.TipoGasto;
import org.springframework.stereotype.Component;

@Component
public class GastoMapper {

    public void copiar(GastoRequestDTO dto, Gasto gasto) {
        gasto.setPeriodo(dto.periodo());
        gasto.setFecha(dto.fecha());
        gasto.setDescripcion(dto.descripcion());
        gasto.setMonto(dto.monto());
        gasto.setRubro(dto.rubro());
        gasto.setTipo(dto.tipo());
        gasto.setPagador(dto.pagador() != null ? dto.pagador() : pagadorHabitual(dto.tipo()));
    }

    private PagadorGasto pagadorHabitual(TipoGasto tipo) {
        return tipo == TipoGasto.ORDINARIO ? PagadorGasto.INQUILINO : PagadorGasto.PROPIETARIO;
    }

    public GastoResponseDTO toResponseDTO(Gasto gasto) {
        Proveedor proveedor = gasto.getProveedor();
        return new GastoResponseDTO(gasto.getId(), gasto.getPeriodo(), gasto.getFecha(), gasto.getDescripcion(),
                gasto.getMonto(), gasto.getRubro(), gasto.getTipo(), gasto.getPagador(),
                proveedor != null ? proveedor.getId() : null, proveedor != null ? proveedor.getNombre() : null,
                gasto.getComprobanteNombre());
    }
}
