package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.ProveedorRequestDTO;
import com.consorcio.gestion.dto.ProveedorResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProveedorService {
    ProveedorResponseDTO create(ProveedorRequestDTO request, Long consorcioId);
    Page<ProveedorResponseDTO> findAllByConsorcioId(Long consorcioId, Pageable pageable);
    ProveedorResponseDTO update(Long id, ProveedorRequestDTO request, Long consorcioId);
    void delete(Long id, Long consorcioId);
}
