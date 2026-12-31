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
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Tasa de mora que tuvo un consorcio antes de la actual. Hace falta para recalcular intereses al anular un cobro. */
@Entity
@Table(name = "tasas_mora_anteriores")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TasaMoraAnterior {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "consorcio_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Consorcio consorcio;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal tasa;

    /** Día en que dejó de regir. */
    @Column(nullable = false)
    private LocalDate hasta;

    /** Momento del cambio: no afecta a las deudas que se cargaron después. */
    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
