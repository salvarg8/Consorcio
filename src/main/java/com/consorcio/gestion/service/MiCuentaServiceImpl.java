package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.AuthResponseDTO;
import com.consorcio.gestion.dto.CambioPasswordRequestDTO;
import com.consorcio.gestion.dto.InfraccionResponseDTO;
import com.consorcio.gestion.dto.MiLiquidacionDTO;
import com.consorcio.gestion.dto.PagoPendienteResponseDTO;
import com.consorcio.gestion.dto.PerfilRequestDTO;
import com.consorcio.gestion.dto.ReservaResponseDTO;
import com.consorcio.gestion.dto.UnidadFuncionalResponseDTO;
import com.consorcio.gestion.dto.UsuarioResponseDTO;
import com.consorcio.gestion.entity.Usuario;
import com.consorcio.gestion.exception.BusinessException;
import com.consorcio.gestion.mapper.InfraccionMapper;
import com.consorcio.gestion.mapper.PagoPendienteMapper;
import com.consorcio.gestion.mapper.ReservaMapper;
import com.consorcio.gestion.mapper.UnidadFuncionalMapper;
import com.consorcio.gestion.mapper.UsuarioMapper;
import com.consorcio.gestion.repository.InfraccionRepository;
import com.consorcio.gestion.repository.LiquidacionUnidadRepository;
import com.consorcio.gestion.repository.PagoPendienteRepository;
import com.consorcio.gestion.repository.ReservaAmenityRepository;
import com.consorcio.gestion.repository.UnidadFuncionalRepository;
import com.consorcio.gestion.repository.UsuarioRepository;
import com.consorcio.gestion.security.SecurityService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MiCuentaServiceImpl implements MiCuentaService {

    private final SecurityService securityService;
    private final PasswordEncoder passwordEncoder;
    private final AccesoService accesoService;
    private final UsuarioRepository usuarioRepository;
    private final UnidadFuncionalRepository unidadFuncionalRepository;
    private final PagoPendienteRepository pagoPendienteRepository;
    private final ReservaAmenityRepository reservaAmenityRepository;
    private final InfraccionRepository infraccionRepository;
    private final LiquidacionUnidadRepository liquidacionUnidadRepository;
    private final UsuarioMapper usuarioMapper;
    private final UnidadFuncionalMapper unidadFuncionalMapper;
    private final PagoPendienteMapper pagoPendienteMapper;
    private final ReservaMapper reservaMapper;
    private final InfraccionMapper infraccionMapper;

    @Override
    @Transactional(readOnly = true)
    public UsuarioResponseDTO getPerfil() {
        return usuarioMapper.toResponseDTO(securityService.getAuthenticatedUser());
    }

    @Override
    @Transactional
    public UsuarioResponseDTO updatePerfil(PerfilRequestDTO request) {
        Usuario usuario = securityService.getAuthenticatedUser();
        usuario.setNombre(request.nombre());
        usuario.setApellido(request.apellido());
        return usuarioMapper.toResponseDTO(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public AuthResponseDTO cambiarPassword(CambioPasswordRequestDTO request) {
        Usuario usuario = securityService.getAuthenticatedUser();
        if (!passwordEncoder.matches(request.actual(), usuario.getPassword())) {
            throw new BusinessException("La contraseña actual no es correcta");
        }
        usuario.setPassword(passwordEncoder.encode(request.nueva()));
        usuarioRepository.save(usuario);
        accesoService.revocar(usuario.getId());
        return accesoService.iniciarSesion(usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UnidadFuncionalResponseDTO> findUnidades(Long consorcioId, Pageable pageable) {
        return unidadFuncionalRepository.findDelUsuario(miId(), consorcioId, pageable).map(unidadFuncionalMapper::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PagoPendienteResponseDTO> findPagos(Long consorcioId, Pageable pageable) {
        return pagoPendienteRepository.findDelUsuario(miId(), consorcioId, pageable).map(pagoPendienteMapper::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReservaResponseDTO> findReservas(Long consorcioId, Pageable pageable) {
        return reservaAmenityRepository.findDelUsuario(miId(), consorcioId, pageable).map(reservaMapper::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InfraccionResponseDTO> findInfracciones(Long consorcioId, Pageable pageable) {
        return infraccionRepository.findDelUsuario(miId(), consorcioId, pageable).map(infraccionMapper::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MiLiquidacionDTO> findLiquidaciones(Long consorcioId, Pageable pageable) {
        return liquidacionUnidadRepository.findPublicadasDelUsuario(miId(), consorcioId, pageable);
    }

    private Long miId() {
        return securityService.getAuthenticatedUser().getId();
    }
}
