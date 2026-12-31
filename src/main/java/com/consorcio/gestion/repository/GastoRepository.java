package com.consorcio.gestion.repository;

import com.consorcio.gestion.entity.Gasto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GastoRepository extends JpaRepository<Gasto, Long> {

    @EntityGraph(attributePaths = "proveedor")
    Page<Gasto> findByConsorcioId(Long consorcioId, Pageable pageable);

    Optional<Gasto> findByIdAndConsorcioId(Long id, Long consorcioId);

    List<Gasto> findByConsorcioIdAndPeriodo(Long consorcioId, String periodo);
}
