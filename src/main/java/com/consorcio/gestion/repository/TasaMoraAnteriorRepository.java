package com.consorcio.gestion.repository;

import com.consorcio.gestion.entity.TasaMoraAnterior;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TasaMoraAnteriorRepository extends JpaRepository<TasaMoraAnterior, Long> {

    List<TasaMoraAnterior> findByConsorcioIdOrderByHastaAscIdAsc(Long consorcioId);
}
