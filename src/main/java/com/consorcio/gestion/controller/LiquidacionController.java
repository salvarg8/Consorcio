package com.consorcio.gestion.controller;

import com.consorcio.gestion.dto.ApiResponseDTO;
import com.consorcio.gestion.dto.LiquidacionGenerarRequestDTO;
import com.consorcio.gestion.dto.LiquidacionMensualResponseDTO;
import com.consorcio.gestion.dto.LiquidacionPublicarRequestDTO;
import com.consorcio.gestion.dto.LiquidacionResumenDTO;
import com.consorcio.gestion.security.SecurityService;
import com.consorcio.gestion.service.ExpensaService;
import com.consorcio.gestion.service.ExpensaService.ExpensaPdf;
import com.consorcio.gestion.service.LiquidacionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/liquidaciones")
@RequiredArgsConstructor
public class LiquidacionController {

    private final LiquidacionService liquidacionService;
    private final ExpensaService expensaService;
    private final SecurityService securityService;

    @PostMapping("/generar")
    @PreAuthorize("hasRole('ADMIN') or hasRole('ENCARGADO')")
    public ResponseEntity<ApiResponseDTO<LiquidacionMensualResponseDTO>> generarLiquidacion(
            @RequestParam("consorcioId") Long consorcioId,
            @Valid @RequestBody LiquidacionGenerarRequestDTO request) {

        securityService.checkConsorcioAccess(consorcioId);
        LiquidacionMensualResponseDTO response = liquidacionService.generar(request.getPeriodo(), consorcioId);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponseDTO.created(response, "Liquidación generada en borrador con éxito")
        );
    }

    @PostMapping("/{id}/publicar")
    @PreAuthorize("hasRole('ADMIN') or hasRole('ENCARGADO')")
    public ResponseEntity<ApiResponseDTO<LiquidacionMensualResponseDTO>> publicarLiquidacion(
            @PathVariable("id") Long id,
            @RequestParam("consorcioId") Long consorcioId,
            @Valid @RequestBody LiquidacionPublicarRequestDTO request) {

        securityService.checkConsorcioAccess(consorcioId);
        LiquidacionMensualResponseDTO response = liquidacionService.publicar(id, consorcioId, request.getGenerarPagosPendientes(),
                request.getFechaVencimiento());
        
        return ResponseEntity.ok(
                ApiResponseDTO.success(response, "Liquidación publicada con éxito")
        );
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO')")
    public ResponseEntity<ApiResponseDTO<List<LiquidacionResumenDTO>>> findAll(@RequestParam("consorcioId") Long consorcioId) {
        securityService.checkConsorcioAccess(consorcioId);
        return ResponseEntity.ok(ApiResponseDTO.success(
                liquidacionService.findAllByConsorcioId(consorcioId), "Liquidaciones obtenidas con éxito"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO')")
    public ResponseEntity<ApiResponseDTO<LiquidacionMensualResponseDTO>> recalcular(
            @PathVariable("id") Long id,
            @RequestParam("consorcioId") Long consorcioId) {
        securityService.checkConsorcioAccess(consorcioId);
        return ResponseEntity.ok(ApiResponseDTO.success(
                liquidacionService.recalcular(id, consorcioId), "Borrador recalculado con éxito"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO')")
    public ResponseEntity<ApiResponseDTO<Void>> anular(
            @PathVariable("id") Long id, @RequestParam("consorcioId") Long consorcioId) {
        securityService.checkConsorcioAccess(consorcioId);
        liquidacionService.anular(id, consorcioId);
        return ResponseEntity.ok(ApiResponseDTO.success(null, "Borrador anulado con éxito"));
    }

    @GetMapping("/unidades/{id}/pdf")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO') or @securityService.isExpensaOfOwnUnit(#id)")
    public ResponseEntity<byte[]> descargarExpensa(@PathVariable("id") Long id) {
        ExpensaPdf pdf = expensaService.getPdf(id, securityService.getConsorcioIdForCurrentUser());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(pdf.nombre(), StandardCharsets.UTF_8).build().toString())
                .body(pdf.contenido());
    }

    @GetMapping("/{periodo}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('ENCARGADO')")
    public ResponseEntity<ApiResponseDTO<LiquidacionMensualResponseDTO>> getLiquidacionPorPeriodo(
            @PathVariable("periodo") String periodo,
            @RequestParam("consorcioId") Long consorcioId) {

        securityService.checkConsorcioAccess(consorcioId);
        LiquidacionMensualResponseDTO response = liquidacionService.getLiquidacionByPeriodo(periodo, consorcioId);
        
        return ResponseEntity.ok(
                ApiResponseDTO.success(response, "Liquidación obtenida con éxito")
        );
    }
}
