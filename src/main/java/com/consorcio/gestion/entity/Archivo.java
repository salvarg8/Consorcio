package com.consorcio.gestion.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/** Contenido de un adjunto. Va en su propia tabla para que los listados no lo carguen. */
@Entity
@Table(name = "archivos")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Archivo {

    public static final int TAMANIO_MAXIMO = 5 * 1024 * 1024;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(name = "tipo_contenido", nullable = false)
    private String tipoContenido;

    @Lob
    @Column(nullable = false, length = TAMANIO_MAXIMO)
    @ToString.Exclude
    private byte[] contenido;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
