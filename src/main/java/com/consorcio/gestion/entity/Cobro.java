package com.consorcio.gestion.entity;

import com.consorcio.gestion.enums.MedioPago;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
import java.util.ArrayList;
import java.util.List;

/** Dinero recibido de una unidad. Se reparte entre sus deudas; lo que sobra queda a favor. */
@Entity
@Table(name = "cobros", uniqueConstraints = {@UniqueConstraint(columnNames = {"consorcio_id", "numero"})})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cobro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "consorcio_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Consorcio consorcio;

    /** Número de recibo, correlativo dentro del consorcio. */
    @Column(nullable = false)
    private Long numero;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unidad_funcional_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private UnidadFuncional unidadFuncional;

    /** Día en que se recibió el dinero: hasta ahí corren los intereses. */
    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private BigDecimal monto;

    /** Parte que todavía no se aplicó a ninguna deuda. */
    @Column(nullable = false)
    private BigDecimal disponible;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MedioPago medio;

    private String observaciones;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registrado_por_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Usuario registradoPor;

    /** Día en que se anuló; null si está vigente. Un cobro anulado no cancela deudas, pero conserva su recibo. */
    @Column(name = "anulado_el")
    private LocalDate anuladoEl;

    @Column(name = "motivo_anulacion")
    private String motivoAnulacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anulado_por_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Usuario anuladoPor;

    @OneToMany(mappedBy = "cobro", cascade = CascadeType.ALL)
    @OrderBy("id")
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Imputacion> imputaciones = new ArrayList<>();

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
