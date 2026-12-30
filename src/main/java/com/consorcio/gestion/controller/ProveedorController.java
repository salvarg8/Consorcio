package com.consorcio.gestion.controller;

import com.consorcio.gestion.dto.ApiResponseDTO;
import com.consorcio.gestion.dto.ProveedorRequestDTO;
import com.consorcio.gestion.dto.ProveedorResponseDTO;
import com.consorcio.gestion.entity.Proveedor;
import com.consorcio.gestion.security.SecurityService;
import com.consorcio.gestion.service.ProveedorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

@RestController
@RequestMapping("/api/v1/providers")
@RequiredArgsConstructor
public class ProveedorController {

    private final ProveedorService proveedorService;
    private final SecurityService securityService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseDTO<ProveedorResponseDTO>> create(@Valid @RequestBody ProveedorRequestDTO request) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponseDTO.created(proveedorService.create(request, consorcioId), "Proveedor creado exitosamente"));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO')")
    public ResponseEntity<ApiResponseDTO<Page<ProveedorResponseDTO>>> findAll(Pageable pageable) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                proveedorService.findAllByConsorcioId(consorcioId, pageable), "Proveedores obtenidos exitosamente"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseDTO<ProveedorResponseDTO>> update(@PathVariable Long id,
                                                                    @Valid @RequestBody ProveedorRequestDTO request) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                proveedorService.update(id, request, consorcioId), "Proveedor actualizado exitosamente"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseDTO<Void>> delete(@PathVariable Long id) {
        proveedorService.delete(id, securityService.getConsorcioIdForCurrentUser());
        return ResponseEntity.ok(ApiResponseDTO.success(null, "Proveedor eliminado exitosamente"));
    }
}
