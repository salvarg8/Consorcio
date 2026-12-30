package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.HorarioOcupadoDTO;
import com.consorcio.gestion.dto.ReservaRequestDTO;
import com.consorcio.gestion.dto.ReservaResponseDTO;
import com.consorcio.gestion.entity.Amenity;
import com.consorcio.gestion.entity.ReservaAmenity;
import com.consorcio.gestion.entity.UnidadFuncional;
import com.consorcio.gestion.entity.Usuario;
import com.consorcio.gestion.enums.EstadoReserva;
import com.consorcio.gestion.exception.BusinessException;
import com.consorcio.gestion.exception.ResourceNotFoundException;
import com.consorcio.gestion.mapper.ReservaMapper;
import com.consorcio.gestion.repository.AmenityRepository;
import com.consorcio.gestion.repository.PagoPendienteRepository;
import com.consorcio.gestion.repository.ReservaAmenityRepository;
import com.consorcio.gestion.repository.UnidadFuncionalRepository;
import com.consorcio.gestion.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservaAmenityServiceImpl implements ReservaAmenityService {

    private static final int MAX_DIAS_CONSULTA = 93;

    private final ReservaAmenityRepository reservaRepository;
    private final UnidadFuncionalRepository unidadFuncionalRepository;
    private final AmenityRepository amenityRepository;
    private final UsuarioRepository usuarioRepository;
    private final ReservaMapper reservaMapper;
    private final PagoPendienteRepository pagoPendienteRepository;

    @Transactional
    public ReservaResponseDTO create(ReservaRequestDTO request, Long consorcioId) {
        // El bloqueo va primero: así las lecturas que siguen ya ven las reservas de quien tenía el turno anterior.
        Amenity amenity = amenityRepository.findAndLockByIdAndConsorcioId(request.amenityId(), consorcioId)
                .orElseThrow(() -> new ResourceNotFoundException("Amenity no encontrado en este consorcio"));

        UnidadFuncional unidad = unidadFuncionalRepository.findByIdAndConsorcioId(request.unidadFuncionalId(),
                        consorcioId)
                .orElseThrow(() -> new ResourceNotFoundException("Unidad Funcional no encontrada en este consorcio"));

        if (!request.horaFin().isAfter(request.horaInicio())) {
            throw new BusinessException("La hora de fin debe ser posterior a la hora de inicio");
        }
        validarReglas(request, amenity, unidad);

        if (reservaRepository.existsSuperpuesta(amenity.getId(), request.fecha(), request.horaInicio(), request.horaFin())) {
            throw new BusinessException("Ya existe una reserva confirmada o pendiente que se superpone con este horario");
        }

        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Usuario creador = usuarioRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario creador no encontrado"));

        ReservaAmenity reserva = ReservaAmenity.builder()
                .unidadFuncional(unidad)
                .amenity(amenity)
                .fecha(request.fecha())
                .horaInicio(request.horaInicio())
                .horaFin(request.horaFin())
                .observaciones(request.observaciones())
                .estado(EstadoReserva.PENDIENTE)
                .usuarioCreador(creador)
                .build();

        return reservaMapper.toResponseDTO(reservaRepository.save(reserva));
    }

    private void validarReglas(ReservaRequestDTO request, Amenity amenity, UnidadFuncional unidad) {
        if (amenity.getHoraApertura() != null && request.horaInicio().isBefore(amenity.getHoraApertura())) {
            throw new BusinessException("El amenity abre a las " + amenity.getHoraApertura());
        }
        if (amenity.getHoraCierre() != null && request.horaFin().isAfter(amenity.getHoraCierre())) {
            throw new BusinessException("El amenity cierra a las " + amenity.getHoraCierre());
        }

        Integer anticipacion = amenity.getAnticipacionMaximaDias();
        if (anticipacion != null && request.fecha().isAfter(LocalDate.now().plusDays(anticipacion))) {
            throw new BusinessException("Se puede reservar con hasta " + anticipacion + " días de anticipación");
        }

        Integer cupo = amenity.getMaxReservasMesPorUnidad();
        YearMonth mes = YearMonth.from(request.fecha());
        if (cupo != null && reservaRepository.countDeUnidad(
                amenity.getId(), unidad.getId(), mes.atDay(1), mes.atEndOfMonth()) >= cupo) {
            throw new BusinessException("La unidad ya usó su cupo de reservas del mes para este amenity (" + cupo + ")");
        }

        if (amenity.isBloqueaMorosos() && pagoPendienteRepository.existsDeudaVencida(unidad.getId(), LocalDate.now())) {
            throw new BusinessException("La unidad tiene deuda vencida y este amenity no admite reservas de morosos");
        }
    }

    @Transactional(readOnly = true)
    public List<HorarioOcupadoDTO> findOcupados(Long amenityId, LocalDate desde, LocalDate hasta, Long consorcioId) {
        if (hasta.isBefore(desde) || desde.plusDays(MAX_DIAS_CONSULTA).isBefore(hasta)) {
            throw new BusinessException("El rango de fechas debe ser de entre 1 y " + MAX_DIAS_CONSULTA + " días");
        }
        Amenity amenity = amenityRepository.findByIdAndConsorcioId(amenityId, consorcioId)
                .orElseThrow(() -> new ResourceNotFoundException("Amenity no encontrado en este consorcio"));
        return reservaRepository.findOcupados(amenity.getId(), desde, hasta);
    }

    @Transactional(readOnly = true)
    public Page<ReservaResponseDTO> findAllByConsorcioId(Long consorcioId, Pageable pageable) {
        return reservaRepository.findByConsorcioId(consorcioId, pageable)
                .map(reservaMapper::toResponseDTO);
    }

    @Transactional(readOnly = true)
    public ReservaResponseDTO findById(Long id, Long consorcioId) {
        ReservaAmenity reserva = getReservaEntityByConsorcio(id, consorcioId);
        return reservaMapper.toResponseDTO(reserva);
    }

    @Transactional
    public ReservaResponseDTO confirm(Long id, Long consorcioId) {
        ReservaAmenity reserva = getReservaEntityByConsorcio(id, consorcioId);

        if (reserva.getEstado() != EstadoReserva.PENDIENTE) {
            throw new BusinessException("Solo se pueden confirmar reservas pendientes");
        }

        reserva.setEstado(EstadoReserva.CONFIRMADA);
        return reservaMapper.toResponseDTO(reservaRepository.save(reserva));
    }

    @Transactional
    public ReservaResponseDTO cancel(Long id, Long consorcioId) {
        ReservaAmenity reserva = getReservaEntityByConsorcio(id, consorcioId);

        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new BusinessException("La reserva ya está cancelada");
        }

        reserva.setEstado(EstadoReserva.CANCELADA);
        return reservaMapper.toResponseDTO(reservaRepository.save(reserva));
    }

    protected ReservaAmenity getReservaEntityByConsorcio(Long id, Long consorcioId) {
        return reservaRepository.findByIdAndConsorcioId(id, consorcioId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada con ID: " + id + " en este consorcio"));
    }
}
