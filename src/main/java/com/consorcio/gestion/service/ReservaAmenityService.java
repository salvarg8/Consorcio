package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.HorarioOcupadoDTO;
import com.consorcio.gestion.dto.ReservaRequestDTO;
import com.consorcio.gestion.dto.ReservaResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface ReservaAmenityService {
    ReservaResponseDTO create(ReservaRequestDTO request, Long consorcioId);
    Page<ReservaResponseDTO> findAllByConsorcioId(Long consorcioId, Pageable pageable);
    ReservaResponseDTO findById(Long id, Long consorcioId);
    ReservaResponseDTO confirm(Long id, Long consorcioId);
    ReservaResponseDTO cancel(Long id, Long consorcioId);

    List<HorarioOcupadoDTO> findOcupados(Long amenityId, LocalDate desde, LocalDate hasta, Long consorcioId);
}
