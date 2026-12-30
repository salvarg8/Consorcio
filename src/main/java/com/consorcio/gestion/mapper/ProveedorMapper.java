package com.consorcio.gestion.mapper;

import com.consorcio.gestion.dto.ProveedorRequestDTO;
import com.consorcio.gestion.dto.ProveedorResponseDTO;
import com.consorcio.gestion.entity.Proveedor;
import org.springframework.stereotype.Component;

@Component
public class ProveedorMapper {

    public void copiar(ProveedorRequestDTO dto, Proveedor proveedor) {
        proveedor.setNombre(dto.nombre().trim());
        proveedor.setCuit(dto.cuit());
        proveedor.setServicio(dto.servicio());
        proveedor.setTelefono(dto.telefono());
        proveedor.setEmail(dto.email());
    }

    public ProveedorResponseDTO toResponseDTO(Proveedor proveedor) {
        return new ProveedorResponseDTO(proveedor.getId(), proveedor.getNombre(), proveedor.getCuit(),
                proveedor.getServicio(), proveedor.getTelefono(), proveedor.getEmail());
    }
}
