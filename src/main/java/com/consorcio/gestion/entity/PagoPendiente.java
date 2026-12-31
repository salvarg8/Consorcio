package com.consorcio.gestion.entity;

import jakarta.persistence.EntityListeners;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.CreatedBy;
import com.consorcio.gestion.enums.EstadoPago;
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
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.Where;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "pagos_pendientes")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@SQLDelete(sql = "UPDATE pagos_pendientes SET activo = false WHERE id = ?")
@Where(clause = "activo = true")
public class PagoPendiente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unidad_funcional_id", nullable = false)
    private UnidadFuncional unidadFuncional;

    @Column(nullable = false)
    private String concepto;

    private String descripcion;

    @Column(nullable = false)
    private BigDecimal monto;

    /** Capital que falta pagar; null en los registros anteriores a la cuenta corriente. */
    private BigDecimal saldo;

    /** Interés ya devengado y no pagado, calculado hasta {@link #interesDesde}. */
    @Column(name = "interes_pendiente")
    private BigDecimal interesPendiente;

    /** Día desde el que falta calcular interés; null significa desde el vencimiento. */
    @Column(name = "interes_desde")
    private LocalDate interesDesde;

    @Column(name = "fecha_vencimiento", nullable = false)
    private LocalDate fechaVencimiento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoPago estado;

    @Column(name = "fecha_pago")
    private LocalDateTime fechaPago;

    /** Liquidación en la que se cobra; null si no se incluyó en ninguna. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "liquidacion_unidad_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private LiquidacionUnidad liquidacionUnidad;

    @Builder.Default
    private boolean activo = true;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @CreatedBy
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id", updatable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Usuario createdBy;

    @LastModifiedBy
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Usuario updatedBy;

    public BigDecimal getSaldo() {
        if (saldo != null) {
            return saldo;
        }
        return estado == EstadoPago.PAGADO ? BigDecimal.ZERO : monto;
    }
}
