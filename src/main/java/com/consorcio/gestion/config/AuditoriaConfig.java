package com.consorcio.gestion.config;

import com.consorcio.gestion.entity.Usuario;
import com.consorcio.gestion.security.UsuarioPrincipal;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/** Completa createdBy y updatedBy con el usuario de la sesión; en las tareas programadas quedan sin cambios. */
@Configuration
@EnableJpaAuditing
public class AuditoriaConfig {

    @Bean
    public AuditorAware<Usuario> auditor(EntityManager entityManager) {
        return () -> Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .map(Authentication::getPrincipal)
                .filter(UsuarioPrincipal.class::isInstance)
                // Una referencia y no una consulta: esto corre en medio del guardado.
                .map(principal -> entityManager.getReference(Usuario.class, ((UsuarioPrincipal) principal).getId()));
    }
}
