package com.consorcio.gestion.controller;

import com.consorcio.gestion.dto.AuthResponseDTO;
import com.consorcio.gestion.dto.ApiResponseDTO;
import com.consorcio.gestion.dto.CambioPasswordRequestDTO;
import com.consorcio.gestion.dto.InfraccionResponseDTO;
import com.consorcio.gestion.dto.MiLiquidacionDTO;
import com.consorcio.gestion.dto.PagoPendienteResponseDTO;
import com.consorcio.gestion.dto.PerfilRequestDTO;
import com.consorcio.gestion.dto.ReservaResponseDTO;
import com.consorcio.gestion.dto.UnidadFuncionalResponseDTO;
import com.consorcio.gestion.dto.UsuarioResponseDTO;
import com.consorcio.gestion.security.SecurityService;
import com.consorcio.gestion.service.MiCuentaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class MiCuentaController {

    private final MiCuentaService miCuentaService;
    private final SecurityService securityService;

    @GetMapping
    public ResponseEntity<ApiResponseDTO<UsuarioResponseDTO>> getPerfil() {
        return ResponseEntity.ok(ApiResponseDTO.success(miCuentaService.getPerfil(), "Perfil obtenido exitosamente"));
    }

    @PutMapping
    public ResponseEntity<ApiResponseDTO<UsuarioResponseDTO>> updatePerfil(@Valid @RequestBody PerfilRequestDTO request) {
        return ResponseEntity.ok(ApiResponseDTO.success(
                miCuentaService.updatePerfil(request), "Perfil actualizado exitosamente"));
    }

    @PutMapping("/password")
    public ResponseEntity<ApiResponseDTO<AuthResponseDTO>> cambiarPassword(@Valid @RequestBody CambioPasswordRequestDTO request) {
        return ResponseEntity.ok(ApiResponseDTO.success(
                miCuentaService.cambiarPassword(request), "Contraseña actualizada exitosamente"));
    }

    @GetMapping("/units")
    public ResponseEntity<ApiResponseDTO<Page<UnidadFuncionalResponseDTO>>> findUnidades(Pageable pageable) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                miCuentaService.findUnidades(consorcioId, pageable), "Unidades obtenidas exitosamente"));
    }

    @GetMapping("/payments")
    public ResponseEntity<ApiResponseDTO<Page<PagoPendienteResponseDTO>>> findPagos(Pageable pageable) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                miCuentaService.findPagos(consorcioId, pageable), "Pagos obtenidos exitosamente"));
    }

    @GetMapping("/reservations")
    public ResponseEntity<ApiResponseDTO<Page<ReservaResponseDTO>>> findReservas(Pageable pageable) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                miCuentaService.findReservas(consorcioId, pageable), "Reservas obtenidas exitosamente"));
    }

    @GetMapping("/infractions")
    public ResponseEntity<ApiResponseDTO<Page<InfraccionResponseDTO>>> findInfracciones(Pageable pageable) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                miCuentaService.findInfracciones(consorcioId, pageable), "Infracciones obtenidas exitosamente"));
    }

    @GetMapping("/settlements")
    public ResponseEntity<ApiResponseDTO<Page<MiLiquidacionDTO>>> findLiquidaciones(Pageable pageable) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                miCuentaService.findLiquidaciones(consorcioId, pageable), "Liquidaciones obtenidas exitosamente"));
    }
}
