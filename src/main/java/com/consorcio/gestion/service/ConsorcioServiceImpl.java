package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.ConsorcioRequestDTO;
import com.consorcio.gestion.dto.ConsorcioResponseDTO;
import com.consorcio.gestion.entity.Administracion;
import com.consorcio.gestion.entity.Consorcio;
import com.consorcio.gestion.entity.Usuario;
import com.consorcio.gestion.enums.RolUsuario;
import com.consorcio.gestion.exception.BusinessException;
import com.consorcio.gestion.exception.ResourceNotFoundException;
import com.consorcio.gestion.mapper.ConsorcioMapper;
import com.consorcio.gestion.repository.AdministracionRepository;
import com.consorcio.gestion.repository.ConsorcioRepository;
import com.consorcio.gestion.security.SecurityService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConsorcioServiceImpl implements ConsorcioService {

    private final ConsorcioRepository consorcioRepository;
    private final AdministracionRepository administracionRepository;
    private final ConsorcioMapper consorcioMapper;
    private final SecurityService securityService;
    private final CuentaCorrienteService cuentaCorrienteService;

    @Transactional(readOnly = true)
    public List<ConsorcioResponseDTO> getAllConsorcios() {
        Usuario usuario = securityService.getAuthenticatedUser();
        Collection<Consorcio> consorcios = usuario.getRol() == RolUsuario.ADMIN
                ? consorcioRepository.findByAdministracionIdIn(securityService.getAdministracionIdsForCurrentUser())
                : usuario.getConsorcios();
        return consorcios.stream()
                .sorted(Comparator.comparing(Consorcio::getId))
                .map(consorcioMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ConsorcioResponseDTO getConsorcioById(Long id) {
        Consorcio consorcio = getConsorcioDeMiAdministracion(id);
        return consorcioMapper.toDto(consorcio);
    }

    @Transactional
    public ConsorcioResponseDTO createConsorcio(ConsorcioRequestDTO requestDTO) {
        if (requestDTO.administracionId() == null) {
            throw new BusinessException("La administración es obligatoria");
        }
        Administracion administracion = getMiAdministracion(requestDTO.administracionId());

        Consorcio consorcio = consorcioMapper.toEntity(requestDTO);
        consorcio.setAdministracion(administracion);
        Consorcio savedConsorcio = consorcioRepository.save(consorcio);
        securityService.getAuthenticatedUser().getConsorcios().add(savedConsorcio);
        return consorcioMapper.toDto(savedConsorcio);
    }

    @Transactional
    public ConsorcioResponseDTO updateConsorcio(Long id, ConsorcioRequestDTO requestDTO) {
        cuentaCorrienteService.bloquear(id);
        Consorcio consorcio = getConsorcioDeMiAdministracion(id);

        consorcio.setNombre(requestDTO.nombre());
        consorcio.setDireccion(requestDTO.direccion());
        consorcio.setCiudad(requestDTO.ciudad());
        consorcio.setCuit(requestDTO.cuit());
        if (requestDTO.interesMensualMora() != null) {
            // Lo devengado hasta hoy se calcula con la tasa vieja; la nueva no es retroactiva.
            cuentaCorrienteService.cerrarIntereses(id);
            consorcio.setInteresMensualMora(requestDTO.interesMensualMora());
        }
        if (requestDTO.administracionId() != null) {
            consorcio.setAdministracion(getMiAdministracion(requestDTO.administracionId()));
        }

        Consorcio updatedConsorcio = consorcioRepository.save(consorcio);
        return consorcioMapper.toDto(updatedConsorcio);
    }

    @Transactional
    public void deleteConsorcio(Long id) {
        Consorcio consorcio = getConsorcioDeMiAdministracion(id);
        // El admin llega a su administración a través de sus consorcios: sin ninguno, no podría volver a entrar.
        boolean conservaOtro = securityService.getAuthenticatedUser().getConsorcios().stream()
                .anyMatch(otro -> !otro.getId().equals(id));
        if (!conservaOtro) {
            throw new BusinessException("No podés eliminar el único consorcio que tenés asignado");
        }
        consorcioRepository.delete(consorcio);
    }

    @Transactional(readOnly = true)
    public List<Long> getConsorcioIdsForAuthenticatedAdmin() {
        Usuario authenticatedUser = securityService.getAuthenticatedUser();
        if (authenticatedUser.getConsorcios() == null || authenticatedUser.getConsorcios().isEmpty()) {
            throw new BusinessException("El usuario autenticado no pertenece a ningún consorcio");
        }

        List<Long> administracionIds = authenticatedUser.getConsorcios().stream()
                .map(Consorcio::getAdministracion)
                .filter(Objects::nonNull)
                .map(Administracion::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (administracionIds.isEmpty()) {
            throw new BusinessException("No se pudo determinar la administración del usuario autenticado");
        }
        if (administracionIds.size() > 1) {
            throw new BusinessException("El usuario administrador no puede pertenecer a más de una administración");
        }

        return consorcioRepository.findIdsByAdministracionId(administracionIds.get(0));
    }

    /** Los consorcios ajenos se informan como inexistentes para no revelar que existen. */
    private Consorcio getConsorcioDeMiAdministracion(Long id) {
        return consorcioRepository.findById(id)
                .filter(consorcio -> securityService.getAdministracionIdsForCurrentUser()
                        .contains(consorcio.getAdministracion().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Consorcio no encontrado con id: " + id));
    }

    private Administracion getMiAdministracion(Long administracionId) {
        if (!securityService.getAdministracionIdsForCurrentUser().contains(administracionId)) {
            throw new AccessDeniedException("El usuario no pertenece a la administración " + administracionId);
        }
        return administracionRepository.findById(administracionId)
                .orElseThrow(() -> new ResourceNotFoundException("Administración no encontrada con id: " + administracionId));
    }
}
