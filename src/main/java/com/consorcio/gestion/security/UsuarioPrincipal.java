package com.consorcio.gestion.security;

import com.consorcio.gestion.entity.Usuario;
import lombok.Getter;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

/** Usuario de la sesión. Lleva el id para no tener que consultarlo al completar la auditoría. */
@Getter
public class UsuarioPrincipal extends User {

    private final Long id;

    public UsuarioPrincipal(Usuario usuario) {
        super(usuario.getEmail(), usuario.getPassword(), usuario.isActivo(), true, true, true,
                AuthorityUtils.createAuthorityList("ROLE_" + usuario.getRol().name()));
        this.id = usuario.getId();
    }
}
