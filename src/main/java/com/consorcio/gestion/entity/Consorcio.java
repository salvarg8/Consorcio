package com.consorcio.gestion.entity;

import jakarta.persistence.FetchType;
import jakarta.persistence.EntityListeners;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.CreatedBy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.Where;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@SQLDelete(sql = "UPDATE consorcio SET activo = false WHERE id = ?")
@Where(clause = "activo = true")
public class Consorcio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;
    private String direccion;
    private String ciudad;
    private String cuit;

    /** Porcentaje mensual, simple y proporcional a los días de atraso; null o 0 = sin interés. */
    @Column(name = "interes_mensual_mora", precision = 5, scale = 2)
    private BigDecimal interesMensualMora;

    private boolean activo = true;

    @ManyToOne
    @JoinColumn(name = "administracion_id", nullable = false)
    private Administracion administracion;

    @OneToMany(mappedBy = "consorcio")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<UnidadFuncional> unidadesFuncionales = new ArrayList<>();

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
}
