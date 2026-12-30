package com.consorcio.gestion.controller;

import com.consorcio.gestion.dto.ApiResponseDTO;
import com.consorcio.gestion.dto.GastoRequestDTO;
import com.consorcio.gestion.dto.GastoResponseDTO;
import com.consorcio.gestion.entity.Archivo;
import com.consorcio.gestion.entity.Gasto;
import com.consorcio.gestion.security.SecurityService;
import com.consorcio.gestion.service.GastoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/expenses")
@RequiredArgsConstructor
public class GastoController {

    private final GastoService gastoService;
    private final SecurityService securityService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseDTO<GastoResponseDTO>> create(@Valid @RequestBody GastoRequestDTO request) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponseDTO.created(gastoService.create(request, consorcioId), "Gasto creado exitosamente"));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO')")
    public ResponseEntity<ApiResponseDTO<Page<GastoResponseDTO>>> findAll(Pageable pageable) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                gastoService.findAllByConsorcioId(consorcioId, pageable), "Gastos obtenidos exitosamente"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseDTO<GastoResponseDTO>> update(@PathVariable Long id,
                                                                    @Valid @RequestBody GastoRequestDTO request) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                gastoService.update(id, request, consorcioId), "Gasto actualizado exitosamente"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseDTO<Void>> delete(@PathVariable Long id) {
        gastoService.delete(id, securityService.getConsorcioIdForCurrentUser());
        return ResponseEntity.ok(ApiResponseDTO.success(null, "Gasto eliminado exitosamente"));
    }

    @PostMapping(value = "/{id}/receipt", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseDTO<GastoResponseDTO>> guardarComprobante(@PathVariable Long id,
                                                                               @RequestPart("archivo") MultipartFile archivo) {
        Long consorcioId = securityService.getConsorcioIdForCurrentUser();
        return ResponseEntity.ok(ApiResponseDTO.success(
                gastoService.guardarComprobante(id, archivo, consorcioId), "Comprobante guardado exitosamente"));
    }

    @GetMapping("/{id}/receipt")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO')")
    public ResponseEntity<byte[]> descargarComprobante(@PathVariable Long id) {
        Archivo archivo = gastoService.findComprobante(id, securityService.getConsorcioIdForCurrentUser());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(archivo.getTipoContenido()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(archivo.getNombre(), StandardCharsets.UTF_8).build().toString())
                .body(archivo.getContenido());
    }
}
