package com.consorcio.gestion.controller;

import com.consorcio.gestion.dto.ApiResponseDTO;
import com.consorcio.gestion.dto.ConsorcioRequestDTO;
import com.consorcio.gestion.dto.ConsorcioResponseDTO;
import com.consorcio.gestion.service.ConsorcioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/consorcios")
@RequiredArgsConstructor
public class ConsorcioController {

    private final ConsorcioService consorcioService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponseDTO<List<ConsorcioResponseDTO>>> getAllConsorcios() {
        List<ConsorcioResponseDTO> consorcios = consorcioService.getAllConsorcios();
        return ResponseEntity.ok(ApiResponseDTO.success(consorcios, "Consorcios obtenidos exitosamente"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<ApiResponseDTO<ConsorcioResponseDTO>> getConsorcioById(@PathVariable Long id) {
        ConsorcioResponseDTO consorcio = consorcioService.getConsorcioById(id);
        return ResponseEntity.ok(ApiResponseDTO.success(consorcio, "Consorcio obtenido exitosamente"));
    }

    @GetMapping("/mis-consorcios")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseDTO<List<Long>>> getMyConsorcioIds() {
        List<Long> consorcioIds = consorcioService.getConsorcioIdsForAuthenticatedAdmin();
        return ResponseEntity.ok(ApiResponseDTO.success(consorcioIds, "IDs de consorcios obtenidos exitosamente"));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseDTO<ConsorcioResponseDTO>> createConsorcio(@Valid @RequestBody ConsorcioRequestDTO requestDTO) {
        ConsorcioResponseDTO consorcio = consorcioService.createConsorcio(requestDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDTO.created(consorcio, "Consorcio creado exitosamente"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseDTO<ConsorcioResponseDTO>> updateConsorcio(
            @PathVariable Long id, @Valid @RequestBody ConsorcioRequestDTO requestDTO) {
        ConsorcioResponseDTO consorcio = consorcioService.updateConsorcio(id, requestDTO);
        return ResponseEntity.ok(ApiResponseDTO.success(consorcio, "Consorcio actualizado exitosamente"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseDTO<Void>> deleteConsorcio(@PathVariable Long id) {
        consorcioService.deleteConsorcio(id);
        return ResponseEntity.ok(ApiResponseDTO.success(null, "Consorcio eliminado exitosamente"));
    }
}
