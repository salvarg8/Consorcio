package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.AuthRequestDTO;
import com.consorcio.gestion.dto.AuthResponseDTO;
import com.consorcio.gestion.entity.Usuario;
import com.consorcio.gestion.exception.ResourceNotFoundException;
import com.consorcio.gestion.repository.UsuarioRepository;
import com.consorcio.gestion.security.IntentosLogin;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UsuarioRepository usuarioRepository;
    private final AuthenticationManager authenticationManager;
    private final AccesoService accesoService;
    private final IntentosLogin intentosLogin;

    /** Valida las credenciales e inicia la sesión. Un usuario dado de baja se rechaza como credenciales incorrectas. */
    @Override
    public AuthResponseDTO login(AuthRequestDTO request) {
        intentosLogin.verificar(request.email());
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        } catch (AuthenticationException e) {
            intentosLogin.registrarFallo(request.email());
            throw e;
        }
        intentosLogin.olvidar(request.email());

        Usuario usuario = usuarioRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        return accesoService.iniciarSesion(usuario);
    }
}
