package com.consorcio.gestion.entity;

import com.consorcio.gestion.enums.TipoToken;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "tokens_usuario")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TokenUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoToken tipo;

    /** SHA-256 del token; el original solo lo tiene quien lo recibió. */
    @Column(nullable = false, unique = true, length = 64)
    private String hash;

    @Column(name = "vence_el", nullable = false)
    private LocalDateTime venceEl;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
