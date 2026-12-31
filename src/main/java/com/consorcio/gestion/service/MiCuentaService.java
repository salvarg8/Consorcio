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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Lo propio del usuario autenticado: su perfil y los movimientos de las unidades que posee o alquila. */
public interface MiCuentaService {

    UsuarioResponseDTO getPerfil();

    UsuarioResponseDTO updatePerfil(PerfilRequestDTO request);

    /** Cierra las demás sesiones y devuelve una nueva para quien hizo el cambio. */
    AuthResponseDTO cambiarPassword(CambioPasswordRequestDTO request);

    Page<UnidadFuncionalResponseDTO> findUnidades(Long consorcioId, Pageable pageable);

    Page<PagoPendienteResponseDTO> findPagos(Long consorcioId, Pageable pageable);

    Page<ReservaResponseDTO> findReservas(Long consorcioId, Pageable pageable);

    Page<InfraccionResponseDTO> findInfracciones(Long consorcioId, Pageable pageable);

    Page<MiLiquidacionDTO> findLiquidaciones(Long consorcioId, Pageable pageable);
}
