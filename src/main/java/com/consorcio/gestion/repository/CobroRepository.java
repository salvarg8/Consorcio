package com.consorcio.gestion.repository;

import com.consorcio.gestion.entity.Cobro;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CobroRepository extends JpaRepository<Cobro, Long> {

    Page<Cobro> findByConsorcioId(Long consorcioId, Pageable pageable);

    Optional<Cobro> findByIdAndConsorcioId(Long id, Long consorcioId);

    List<Cobro> findByUnidadFuncionalId(Long unidadFuncionalId);

    @Query("SELECT c FROM Cobro c WHERE c.unidadFuncional.id = :unidadId AND c.disponible > 0 ORDER BY c.fecha, c.id")
    List<Cobro> findConSaldoAFavor(@Param("unidadId") Long unidadId);

    @Query("SELECT c FROM Cobro c WHERE c.consorcio.id = :consorcioId AND c.disponible > 0")
    List<Cobro> findConSaldoAFavorDeConsorcio(@Param("consorcioId") Long consorcioId);

    @Query("SELECT COALESCE(MAX(c.numero), 0) FROM Cobro c WHERE c.consorcio.id = :consorcioId")
    long findUltimoNumero(@Param("consorcioId") Long consorcioId);

    @Query("SELECT c.unidadFuncional.id FROM Cobro c WHERE c.id = :id")
    Optional<Long> findUnidadFuncionalIdById(@Param("id") Long id);
}
