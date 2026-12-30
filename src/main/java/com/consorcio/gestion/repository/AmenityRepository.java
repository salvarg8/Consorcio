package com.consorcio.gestion.repository;

import com.consorcio.gestion.entity.Amenity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AmenityRepository extends JpaRepository<Amenity, Long> {
    @Query("SELECT a FROM Amenity a WHERE a.consorcio.id = :consorcioId AND a.habilitado = true")
    Page<Amenity> findByConsorcioId(@Param("consorcioId") Long consorcioId, Pageable pageable);
    @Query("SELECT a FROM Amenity a WHERE a.id = :id AND a.consorcio.id = :consorcioId AND a.habilitado = true")
    Optional<Amenity> findByIdAndConsorcioId(@Param("id") Long id, @Param("consorcioId") Long consorcioId);

    /** Bloquea el amenity hasta el fin de la transacción: las reservas del mismo espacio se crean de a una. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Amenity a WHERE a.id = :id AND a.consorcio.id = :consorcioId AND a.habilitado = true")
    Optional<Amenity> findAndLockByIdAndConsorcioId(@Param("id") Long id, @Param("consorcioId") Long consorcioId);
    boolean existsByNombreAndConsorcioIdAndHabilitadoTrue(String nombre, Long consorcioId);
}
