package com.consorcio.gestion.controller;

import com.consorcio.gestion.dto.DefinirClaveRequestDTO;
import com.consorcio.gestion.dto.RecuperarClaveRequestDTO;
import com.consorcio.gestion.dto.RefreshRequestDTO;
import com.consorcio.gestion.service.AccesoService;
import com.consorcio.gestion.dto.ApiResponseDTO;
import com.consorcio.gestion.dto.AuthRequestDTO;
import com.consorcio.gestion.dto.AuthResponseDTO;
import com.consorcio.gestion.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final AccesoService accesoService;

    /**
     * Endpoint para la autenticación de usuarios.
     * Recibe las credenciales del usuario y, si son válidas, devuelve un token JWT para futuras solicitudes.
     *
     * @param request {@link AuthRequestDTO} que contiene el email y la contraseña del usuario.
     * @return {@link ResponseEntity} con un {@link ApiResponseDTO} que encapsula el {@link AuthResponseDTO}
     *         con el token JWT y los datos del usuario, o un mensaje de error si la autenticación falla.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponseDTO<AuthResponseDTO>> login(@Valid @RequestBody AuthRequestDTO request) {
        AuthResponseDTO response = authService.login(request);
        
        return ResponseEntity.ok(ApiResponseDTO.<AuthResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Login exitoso")
                .data(response)
                .build());
    }

    /** Devuelve un token nuevo mientras la sesión siga vigente. */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponseDTO<AuthResponseDTO>> refresh(@Valid @RequestBody RefreshRequestDTO request) {
        return ResponseEntity.ok(ApiResponseDTO.success(
                accesoService.renovarSesion(request.refreshToken()), "Sesión renovada"));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponseDTO<Void>> logout(@Valid @RequestBody RefreshRequestDTO request) {
        accesoService.cerrarSesion(request.refreshToken());
        return ResponseEntity.ok(ApiResponseDTO.success(null, "Sesión cerrada"));
    }

    /** Responde lo mismo esté o no registrado el email. */
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponseDTO<Void>> forgotPassword(@Valid @RequestBody RecuperarClaveRequestDTO request) {
        accesoService.recuperarClave(request.email());
        return ResponseEntity.ok(ApiResponseDTO.success(null, "Si el email está registrado, va a recibir un link"));
    }

    /** Sirve para la invitación y para recuperar la contraseña. */
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponseDTO<Void>> resetPassword(@Valid @RequestBody DefinirClaveRequestDTO request) {
        accesoService.definirClave(request.token(), request.password());
        return ResponseEntity.ok(ApiResponseDTO.success(null, "Contraseña actualizada"));
    }
}
