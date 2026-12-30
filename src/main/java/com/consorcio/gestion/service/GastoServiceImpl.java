package com.consorcio.gestion.service;

import com.consorcio.gestion.dto.GastoRequestDTO;
import com.consorcio.gestion.dto.GastoResponseDTO;
import com.consorcio.gestion.entity.Archivo;
import com.consorcio.gestion.entity.Gasto;
import com.consorcio.gestion.entity.Proveedor;
import com.consorcio.gestion.enums.EstadoLiquidacion;
import com.consorcio.gestion.exception.BusinessException;
import com.consorcio.gestion.exception.ResourceNotFoundException;
import com.consorcio.gestion.mapper.GastoMapper;
import com.consorcio.gestion.repository.ConsorcioRepository;
import com.consorcio.gestion.repository.GastoRepository;
import com.consorcio.gestion.repository.LiquidacionMensualRepository;
import com.consorcio.gestion.repository.ProveedorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class GastoServiceImpl implements GastoService {

    private final GastoRepository gastoRepository;
    private final ProveedorRepository proveedorRepository;
    private final ConsorcioRepository consorcioRepository;
    private final LiquidacionMensualRepository liquidacionMensualRepository;
    private final GastoMapper gastoMapper;

    @Override
    @Transactional
    public GastoResponseDTO create(GastoRequestDTO request, Long consorcioId) {
        verificarPeriodoAbierto(request.periodo(), consorcioId);
        Gasto gasto = Gasto.builder().consorcio(consorcioRepository.getReferenceById(consorcioId)).build();
        completar(gasto, request, consorcioId);
        return gastoMapper.toResponseDTO(gastoRepository.save(gasto));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<GastoResponseDTO> findAllByConsorcioId(Long consorcioId, Pageable pageable) {
        return gastoRepository.findByConsorcioId(consorcioId, pageable).map(gastoMapper::toResponseDTO);
    }

    @Override
    @Transactional
    public GastoResponseDTO update(Long id, GastoRequestDTO request, Long consorcioId) {
        Gasto gasto = getGasto(id, consorcioId);
        verificarPeriodoAbierto(gasto.getPeriodo(), consorcioId);
        verificarPeriodoAbierto(request.periodo(), consorcioId);
        completar(gasto, request, consorcioId);
        return gastoMapper.toResponseDTO(gasto);
    }

    @Override
    @Transactional
    public void delete(Long id, Long consorcioId) {
        Gasto gasto = getGasto(id, consorcioId);
        verificarPeriodoAbierto(gasto.getPeriodo(), consorcioId);
        gastoRepository.delete(gasto);
    }

    @Override
    @Transactional
    public GastoResponseDTO guardarComprobante(Long id, MultipartFile archivo, Long consorcioId) {
        Gasto gasto = getGasto(id, consorcioId);
        Archivo comprobante = Adjuntos.leer(archivo);
        gasto.setComprobante(comprobante);
        gasto.setComprobanteNombre(comprobante.getNombre());
        return gastoMapper.toResponseDTO(gasto);
    }

    @Override
    @Transactional(readOnly = true)
    public Archivo findComprobante(Long id, Long consorcioId) {
        Archivo comprobante = getGasto(id, consorcioId).getComprobante();
        if (comprobante == null) {
            throw new ResourceNotFoundException("El gasto no tiene comprobante");
        }
        // Se leen los datos acá porque fuera de la transacción ya no se pueden cargar.
        return Archivo.builder().nombre(comprobante.getNombre()).tipoContenido(comprobante.getTipoContenido())
                .contenido(comprobante.getContenido()).build();
    }

    private void completar(Gasto gasto, GastoRequestDTO request, Long consorcioId) {
        gastoMapper.copiar(request, gasto);
        Proveedor actual = gasto.getProveedor();
        if (request.proveedorId() == null) {
            gasto.setProveedor(null);
        } else if (actual == null || !actual.getId().equals(request.proveedorId())) {
            gasto.setProveedor(proveedorRepository.findByIdAndConsorcioIdAndActivoTrue(request.proveedorId(), consorcioId)
                    .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado en este consorcio")));
        }
    }

    private void verificarPeriodoAbierto(String periodo, Long consorcioId) {
        liquidacionMensualRepository.findByConsorcioIdAndPeriodo(consorcioId, periodo)
                .filter(liquidacion -> liquidacion.getEstado() == EstadoLiquidacion.PUBLICADA)
                .ifPresent(liquidacion -> {
                    throw new BusinessException("La liquidación de " + periodo + " ya está publicada: sus gastos no se pueden cambiar");
                });
    }

    private Gasto getGasto(Long id, Long consorcioId) {
        return gastoRepository.findByIdAndConsorcioId(id, consorcioId)
                .orElseThrow(() -> new ResourceNotFoundException("Gasto no encontrado en este consorcio"));
    }
}
