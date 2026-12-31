package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.GastoRequestDTO;
import com.consorcio.gestion.dto.GastoResponseDTO;
import com.consorcio.gestion.entity.Archivo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface GastoService {
    GastoResponseDTO create(GastoRequestDTO request, Long consorcioId);
    Page<GastoResponseDTO> findAllByConsorcioId(Long consorcioId, Pageable pageable);
    GastoResponseDTO update(Long id, GastoRequestDTO request, Long consorcioId);
    void delete(Long id, Long consorcioId);

    /** Adjunta el comprobante, o reemplaza el que había. */
    GastoResponseDTO guardarComprobante(Long id, MultipartFile archivo, Long consorcioId);
    Archivo findComprobante(Long id, Long consorcioId);
}
