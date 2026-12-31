package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.ProveedorRequestDTO;
import com.consorcio.gestion.dto.ProveedorResponseDTO;
import com.consorcio.gestion.entity.Proveedor;
import com.consorcio.gestion.exception.BusinessException;
import com.consorcio.gestion.exception.ResourceNotFoundException;
import com.consorcio.gestion.mapper.ProveedorMapper;
import com.consorcio.gestion.repository.ConsorcioRepository;
import com.consorcio.gestion.repository.ProveedorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProveedorServiceImpl implements ProveedorService {

    private final ProveedorRepository proveedorRepository;
    private final ConsorcioRepository consorcioRepository;
    private final ProveedorMapper proveedorMapper;

    @Override
    @Transactional
    public ProveedorResponseDTO create(ProveedorRequestDTO request, Long consorcioId) {
        verificarNombreLibre(request.nombre(), consorcioId);
        Proveedor proveedor = Proveedor.builder().consorcio(consorcioRepository.getReferenceById(consorcioId)).build();
        proveedorMapper.copiar(request, proveedor);
        return proveedorMapper.toResponseDTO(proveedorRepository.save(proveedor));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProveedorResponseDTO> findAllByConsorcioId(Long consorcioId, Pageable pageable) {
        return proveedorRepository.findByConsorcioIdAndActivoTrue(consorcioId, pageable).map(proveedorMapper::toResponseDTO);
    }

    @Override
    @Transactional
    public ProveedorResponseDTO update(Long id, ProveedorRequestDTO request, Long consorcioId) {
        Proveedor proveedor = getProveedor(id, consorcioId);
        if (!proveedor.getNombre().equalsIgnoreCase(request.nombre().trim())) {
            verificarNombreLibre(request.nombre(), consorcioId);
        }
        proveedorMapper.copiar(request, proveedor);
        return proveedorMapper.toResponseDTO(proveedor);
    }

    @Override
    @Transactional
    public void delete(Long id, Long consorcioId) {
        getProveedor(id, consorcioId).setActivo(false);
    }

    private void verificarNombreLibre(String nombre, Long consorcioId) {
        if (proveedorRepository.existsByNombreIgnoreCaseAndConsorcioIdAndActivoTrue(nombre.trim(), consorcioId)) {
            throw new BusinessException("Ya existe un proveedor con ese nombre");
        }
    }

    private Proveedor getProveedor(Long id, Long consorcioId) {
        return proveedorRepository.findByIdAndConsorcioIdAndActivoTrue(id, consorcioId)
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado en este consorcio"));
    }
}
