package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.AuthResponseDTO;
import com.consorcio.gestion.entity.Usuario;

/** Sesiones renovables y links por email para definir la contraseña. */
public interface AccesoService {

    AuthResponseDTO iniciarSesion(Usuario usuario);

    AuthResponseDTO renovarSesion(String refreshToken);

    void cerrarSesion(String refreshToken);

    /** Cierra todas las sesiones del usuario y anula sus links pendientes. */
    void revocar(Long usuarioId);

    void invitar(Usuario usuario);

    /** No informa si el email está registrado. */
    void recuperarClave(String email);

    void definirClave(String token, String password);

    void borrarVencidos();
}
