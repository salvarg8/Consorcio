package com.consorcio.gestion.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LiquidacionUnidadResponseDTO {
    private Long id;
    private Long unidadFuncionalId;
    private String unidadFuncionalIdentificador;
    private BigDecimal coeficienteAplicado;
    private BigDecimal expensaBaseCalculada;
    private BigDecimal totalOrdinarias;
    private BigDecimal totalExtraordinarias;
    private BigDecimal totalFondoReserva;
    private BigDecimal totalPropietario;
    private BigDecimal totalInfraccionesMes;
    private BigDecimal totalAmenitiesMes;
    private BigDecimal totalPagar;
    /** Deuda previa con intereses (negativa si era a favor); no está incluida en totalPagar. */
    private BigDecimal saldoAnterior;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
