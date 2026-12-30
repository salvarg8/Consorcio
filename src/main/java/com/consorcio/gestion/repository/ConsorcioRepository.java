package com.consorcio.gestion.repository;

import com.consorcio.gestion.entity.Consorcio;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ConsorcioRepository extends JpaRepository<Consorcio, Long> {
    @Query("SELECT c.id FROM Consorcio c WHERE c.administracion.id = :administracionId")
    List<Long> findIdsByAdministracionId(@Param("administracionId") Long administracionId);

    /** Bloquea el consorcio hasta el fin de la transacción: sus cobros y deudas se registran de a uno. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Consorcio c WHERE c.id = :id")
    Optional<Consorcio> findAndLockById(@Param("id") Long id);

    List<Consorcio> findByAdministracionIdIn(Collection<Long> administracionIds);

    boolean existsByIdAndAdministracionIdIn(Long id, Collection<Long> administracionIds);
}
