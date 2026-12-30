package com.consorcio.gestion.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Parte de un cobro que se aplicó a una deuda. */
@Entity
@Table(name = "imputaciones")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Imputacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cobro_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Cobro cobro;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pago_pendiente_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private PagoPendiente pagoPendiente;

    @Column(nullable = false)
    private BigDecimal capital;

    @Column(nullable = false)
    private BigDecimal interes;

    /** Día desde el que el capital pagado dejó de generar interés; si el cobro se anula, vuelve a correr desde ahí. */
    @Column(name = "sin_interes_desde", nullable = false)
    private LocalDate sinInteresDesde;

    /** true si se aplicó después de emitir el recibo, usando el saldo a favor que había dejado el cobro. */
    @Column(name = "desde_saldo_a_favor", nullable = false)
    private boolean desdeSaldoAFavor;
}
