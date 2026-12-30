package com.consorcio.gestion.repository;

import com.consorcio.gestion.entity.Proveedor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {

    Page<Proveedor> findByConsorcioIdAndActivoTrue(Long consorcioId, Pageable pageable);

    Optional<Proveedor> findByIdAndConsorcioIdAndActivoTrue(Long id, Long consorcioId);

    boolean existsByNombreIgnoreCaseAndConsorcioIdAndActivoTrue(String nombre, Long consorcioId);
}
