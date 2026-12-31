package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.AuthResponseDTO;
import com.consorcio.gestion.entity.TokenUsuario;
import com.consorcio.gestion.entity.Usuario;
import com.consorcio.gestion.enums.TipoToken;
import com.consorcio.gestion.exception.BusinessException;
import com.consorcio.gestion.exception.UnauthorizedException;
import com.consorcio.gestion.mapper.UsuarioMapper;
import com.consorcio.gestion.repository.TokenUsuarioRepository;
import com.consorcio.gestion.repository.UsuarioRepository;
import com.consorcio.gestion.security.IntentosLogin;
import com.consorcio.gestion.security.JwtService;
import com.consorcio.gestion.security.UsuarioPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AccesoServiceImpl implements AccesoService {

    private static final Duration DURACION_SESION = Duration.ofDays(30);
    private static final Duration DURACION_INVITACION = Duration.ofDays(7);
    private static final Duration DURACION_RECUPERACION = Duration.ofHours(1);
    /** Entre un email y otro a la misma persona, para que nadie le llene la casilla. */
    private static final Duration ESPERA_ENTRE_EMAILS = Duration.ofMinutes(2);

    private final TokenUsuarioRepository tokenRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioMapper usuarioMapper;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final IntentosLogin intentosLogin;
    private final ApplicationEventPublisher eventos;
    private final SecureRandom azar = new SecureRandom();

    @Value("${spring.mail.host:}")
    private String servidorDeCorreo;
    @Value("${app.url}")
    private String urlDelSitio;

    @Override
    @Transactional
    public AuthResponseDTO iniciarSesion(Usuario usuario) {
        return respuesta(usuario, crearToken(usuario, TipoToken.SESION, DURACION_SESION));
    }

    /** El token de renovación no cambia en cada uso: con dos pestañas abiertas, una dejaría afuera a la otra. */
    @Override
    @Transactional(readOnly = true)
    public AuthResponseDTO renovarSesion(String refreshToken) {
        Usuario usuario = tokenRepository
                .findByHashAndTipoAndVenceElAfter(hash(refreshToken), TipoToken.SESION, LocalDateTime.now())
                .map(TokenUsuario::getUsuario)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new UnauthorizedException("La sesión no es válida o venció. Volvé a iniciar sesión."));
        return respuesta(usuario, refreshToken);
    }

    @Override
    @Transactional
    public void cerrarSesion(String refreshToken) {
        tokenRepository.borrar(hash(refreshToken), TipoToken.SESION);
    }

    @Override
    @Transactional
    public void revocar(Long usuarioId) {
        tokenRepository.borrarDelUsuario(usuarioId);
    }

    @Override
    @Transactional
    public void invitar(Usuario usuario) {
        if (servidorDeCorreo.isBlank()) {
            throw new BusinessException("Ingresá una contraseña: para invitar por email falta configurar el envío de correo");
        }
        mandarLink(usuario, DURACION_INVITACION, "Tu acceso al consorcio", "La administración te creó un usuario. "
                + "Para empezar, elegí tu contraseña con este link, que vence en 7 días:");
    }

    @Override
    @Transactional
    public void recuperarClave(String email) {
        if (servidorDeCorreo.isBlank()) {
            throw new BusinessException("El envío de emails no está configurado. Pedile una contraseña nueva a la administración.");
        }
        usuarioRepository.findByEmail(email.trim())
                .filter(Usuario::isActivo)
                .filter(usuario -> !tokenRepository.existsByUsuarioIdAndTipoAndCreatedAtAfter(
                        usuario.getId(), TipoToken.CLAVE, LocalDateTime.now().minus(ESPERA_ENTRE_EMAILS)))
                .ifPresent(usuario -> mandarLink(usuario, DURACION_RECUPERACION, "Recuperar tu contraseña",
                        "Recibimos un pedido para cambiar tu contraseña. Elegí una nueva con este link, que vence en 1 hora:"));
    }

    @Override
    @Transactional
    public void definirClave(String token, String password) {
        Usuario usuario = tokenRepository
                .findByHashAndTipoAndVenceElAfter(hash(token), TipoToken.CLAVE, LocalDateTime.now())
                .map(TokenUsuario::getUsuario)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new BusinessException("El link ya se usó o venció. Pedí uno nuevo."));
        usuario.setPassword(passwordEncoder.encode(password));
        usuarioRepository.save(usuario);
        // Quien tuviera la contraseña anterior queda afuera.
        tokenRepository.borrarDelUsuario(usuario.getId());
        intentosLogin.olvidar(usuario.getEmail());
    }

    @Override
    @Transactional
    public void borrarVencidos() {
        tokenRepository.borrarVencidos(LocalDateTime.now());
    }

    private void mandarLink(Usuario usuario, Duration duracion, String asunto, String texto) {
        String token = crearToken(usuario, TipoToken.CLAVE, duracion);
        // Después del #: esa parte de la dirección no viaja al servidor ni queda en sus registros.
        eventos.publishEvent(new CorreoDeAcceso(usuario.getEmail(), asunto, """
                Hola, %s:

                %s
                %s/nueva-clave#%s

                Si no esperabas este email, podés ignorarlo.
                """.formatted(usuario.getNombre(), texto, urlDelSitio, token)));
    }

    private String crearToken(Usuario usuario, TipoToken tipo, Duration duracion) {
        byte[] bytes = new byte[32];
        azar.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        LocalDateTime ahora = LocalDateTime.now();
        tokenRepository.save(TokenUsuario.builder().usuario(usuario).tipo(tipo).hash(hash(token))
                .createdAt(ahora).venceEl(ahora.plus(duracion)).build());
        return token;
    }

    private AuthResponseDTO respuesta(Usuario usuario, String refreshToken) {
        Map<String, Object> datos = new HashMap<>(Map.of("rol", usuario.getRol().name(), "id", usuario.getId()));
        return AuthResponseDTO.builder()
                .token(jwtService.generateToken(datos, new UsuarioPrincipal(usuario)))
                .refreshToken(refreshToken)
                .usuario(usuarioMapper.toResponseDTO(usuario))
                .build();
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
