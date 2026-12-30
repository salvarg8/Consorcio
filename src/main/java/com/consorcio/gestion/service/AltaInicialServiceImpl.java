package com.consorcio.gestion.service;

import com.consorcio.gestion.config.AltaInicialProperties;
import com.consorcio.gestion.entity.Administracion;
import com.consorcio.gestion.entity.Consorcio;
import com.consorcio.gestion.entity.Usuario;
import com.consorcio.gestion.enums.RolUsuario;
import com.consorcio.gestion.repository.AdministracionRepository;
import com.consorcio.gestion.repository.ConsorcioRepository;
import com.consorcio.gestion.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AltaInicialServiceImpl implements AltaInicialService {

    private static final int MIN_PASSWORD = 8;

    private final AdministracionRepository administracionRepository;
    private final ConsorcioRepository consorcioRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void crearSiLaBaseEstaVacia(AltaInicialProperties datos) {
        if (usuarioRepository.count() > 0) {
            return;
        }
        if (!StringUtils.hasText(datos.adminEmail())) {
            log.warn("No hay usuarios. Para crear el primer administrador definí ADMIN_EMAIL y ADMIN_PASSWORD y reiniciá.");
            return;
        }
        if (datos.adminPassword() == null || datos.adminPassword().length() < MIN_PASSWORD) {
            throw new IllegalStateException("ADMIN_PASSWORD debe tener al menos " + MIN_PASSWORD + " caracteres");
        }

        Administracion administracion = administracionRepository.save(
                Administracion.builder().nombre(datos.administracionNombre()).build());

        Consorcio consorcio = new Consorcio();
        consorcio.setNombre(datos.consorcioNombre());
        consorcio.setAdministracion(administracion);
        consorcio = consorcioRepository.save(consorcio);

        usuarioRepository.save(Usuario.builder()
                .nombre(datos.adminNombre())
                .apellido(datos.adminApellido())
                .email(datos.adminEmail().trim())
                .password(passwordEncoder.encode(datos.adminPassword()))
                .rol(RolUsuario.ADMIN)
                .consorcios(new HashSet<>(Set.of(consorcio)))
                .build());
        log.info("Alta inicial completa: ya se puede ingresar con el email configurado en ADMIN_EMAIL.");
    }
}
