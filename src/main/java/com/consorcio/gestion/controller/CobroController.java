package com.consorcio.gestion.controller;

import com.consorcio.gestion.dto.AnulacionRequestDTO;
import com.consorcio.gestion.dto.ApiResponseDTO;
import com.consorcio.gestion.dto.CobroRequestDTO;
import com.consorcio.gestion.dto.CobroResponseDTO;
import com.consorcio.gestion.dto.EstadoCuentaDTO;
import com.consorcio.gestion.security.SecurityService;
import com.consorcio.gestion.service.CuentaCorrienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CobroController {

    private final CuentaCorrienteService cuentaCorrienteService;
    private final SecurityService securityService;

    @PostMapping("/collections")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO')")
    public ResponseEntity<ApiResponseDTO<CobroResponseDTO>> create(@Valid @RequestBody CobroRequestDTO request) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponseDTO.created(
                cuentaCorrienteService.registrarCobro(request, consorcioId), "Pago registrado exitosamente"));
    }

    @GetMapping("/collections")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO')")
    public ResponseEntity<ApiResponseDTO<Page<CobroResponseDTO>>> findAll(Pageable pageable) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                cuentaCorrienteService.findCobros(consorcioId, pageable), "Recibos obtenidos exitosamente"));
    }

    @GetMapping("/collections/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO') or @securityService.isCollectionOfOwnUnit(#id)")
    public ResponseEntity<ApiResponseDTO<CobroResponseDTO>> findById(@PathVariable Long id) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                cuentaCorrienteService.findCobro(id, consorcioId), "Recibo obtenido exitosamente"));
    }

    @PostMapping("/collections/{id}/void")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseDTO<CobroResponseDTO>> anular(@PathVariable Long id,
                                                                   @Valid @RequestBody AnulacionRequestDTO request) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                cuentaCorrienteService.anularCobro(id, request.motivo(), consorcioId), "Recibo anulado exitosamente"));
    }

    @GetMapping("/units/{id}/account")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO') or @securityService.isOwnerOrTenantOfUnit(#id)")
    public ResponseEntity<ApiResponseDTO<EstadoCuentaDTO>> getEstadoCuenta(@PathVariable Long id) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                cuentaCorrienteService.getEstadoCuenta(id, consorcioId), "Estado de cuenta obtenido exitosamente"));
    }
}
