package com.consorcio.gestion.security;

import com.consorcio.gestion.entity.Consorcio;
import com.consorcio.gestion.entity.Usuario;
import com.consorcio.gestion.enums.RolUsuario;
import com.consorcio.gestion.exception.BusinessException;
import com.consorcio.gestion.repository.CobroRepository;
import com.consorcio.gestion.repository.ConsorcioRepository;
import com.consorcio.gestion.repository.InfraccionRepository;
import com.consorcio.gestion.repository.LiquidacionUnidadRepository;
import com.consorcio.gestion.repository.PagoPendienteRepository;
import com.consorcio.gestion.repository.ReservaAmenityRepository;
import com.consorcio.gestion.repository.UnidadFuncionalRepository;
import com.consorcio.gestion.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;
import java.util.Set;

@Service("securityService")
@RequiredArgsConstructor
public class SecurityService {

    public static final String CONSORCIO_HEADER = "X-Consorcio-Id";

    private final UsuarioRepository usuarioRepository;
    private final UnidadFuncionalRepository unidadFuncionalRepository;
    private final ConsorcioRepository consorcioRepository;
    private final PagoPendienteRepository pagoPendienteRepository;
    private final CobroRepository cobroRepository;
    private final InfraccionRepository infraccionRepository;
    private final LiquidacionUnidadRepository liquidacionUnidadRepository;
    private final ReservaAmenityRepository reservaAmenityRepository;

    public boolean isOwner(Long userId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof UserDetails) {
            String username = ((UserDetails) principal).getUsername();
            Optional<Usuario> usuarioOpt = usuarioRepository.findByEmail(username);
            
            return usuarioOpt.isPresent() && usuarioOpt.get().getId().equals(userId);
        }
        return false;
    }

    public boolean isOwnerOrTenantOfUnit(Long unitId) {
        Long userId = getAuthenticatedUser().getId();
        return unidadFuncionalRepository.existsByIdAndPropietarioId(unitId, userId)
                || unidadFuncionalRepository.existsByIdAndInquilinoId(unitId, userId);
    }

    public boolean isOwnerOfUnit(Long unitId) {
        return unidadFuncionalRepository.existsByIdAndPropietarioId(unitId, getAuthenticatedUser().getId());
    }

    public boolean isPaymentOfOwnUnit(Long pagoId) {
        return pagoPendienteRepository.findUnidadFuncionalIdById(pagoId).map(this::isOwnerOrTenantOfUnit).orElse(false);
    }

    public boolean isCollectionOfOwnUnit(Long cobroId) {
        return cobroRepository.findUnidadFuncionalIdById(cobroId).map(this::isOwnerOrTenantOfUnit).orElse(false);
    }

    public boolean isExpensaOfOwnUnit(Long liquidacionUnidadId) {
        return liquidacionUnidadRepository.findUnidadFuncionalIdById(liquidacionUnidadId)
                .map(this::isOwnerOrTenantOfUnit).orElse(false);
    }

    public boolean isInfractionOfOwnUnit(Long infraccionId) {
        return infraccionRepository.findUnidadFuncionalIdById(infraccionId).map(this::isOwnerOrTenantOfUnit).orElse(false);
    }

    public boolean isReservationOfOwnUnit(Long reservaId) {
        return reservaAmenityRepository.findUnidadFuncionalIdById(reservaId).map(this::isOwnerOrTenantOfUnit).orElse(false);
    }

    /** Administraciones a las que pertenece el usuario a través de sus consorcios. */
    public Set<Long> getAdministracionIdsForCurrentUser() {
        return usuarioRepository.findAdministracionIdsById(getAuthenticatedUser().getId());
    }

    /**
     * Un ADMIN accede a todos los consorcios de su administración; el resto de los roles,
     * solo a los consorcios que tiene asignados.
     */
    public boolean canAccessConsorcio(Long consorcioId) {
        Usuario currentUser = getAuthenticatedUser();
        if (currentUser.getRol() == RolUsuario.ADMIN) {
            return consorcioRepository.existsByIdAndAdministracionIdIn(consorcioId, getAdministracionIdsForCurrentUser());
        }
        return usuarioRepository.findByIdAndConsorcioId(currentUser.getId(), consorcioId).isPresent();
    }

    public void checkConsorcioAccess(Long consorcioId) {
        if (!canAccessConsorcio(consorcioId)) {
            throw new AccessDeniedException("El usuario no tiene acceso al consorcio " + consorcioId);
        }
    }

    public Usuario getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BusinessException("Usuario no autenticado");
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof UserDetails) {
            String username = ((UserDetails) principal).getUsername();
            return usuarioRepository.findByEmail(username)
                    .orElseThrow(() -> new BusinessException("Usuario no encontrado"));
        }
        throw new BusinessException("Principal no válido");
    }

    /**
     * Consorcio sobre el que opera la petición: el del header X-Consorcio-Id si vino (validando el acceso)
     * o, si no, el primero de los que el usuario tiene asignados.
     */
    public Long getConsorcioIdForCurrentUser() {
        Long solicitado = getConsorcioIdFromHeader();
        if (solicitado != null) {
            checkConsorcioAccess(solicitado);
            return solicitado;
        }

        Usuario currentUser = getAuthenticatedUser();
        if (currentUser.getConsorcios() == null || currentUser.getConsorcios().isEmpty()) {
            throw new BusinessException("El usuario no pertenece a ningún consorcio");
        }
        return currentUser.getConsorcios().stream().map(Consorcio::getId).min(Long::compare).orElseThrow();
    }

    private Long getConsorcioIdFromHeader() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        String valor = attributes.getRequest().getHeader(CONSORCIO_HEADER);
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(valor.trim());
        } catch (NumberFormatException ex) {
            throw new BusinessException("El header " + CONSORCIO_HEADER + " debe ser un número");
        }
    }
}
