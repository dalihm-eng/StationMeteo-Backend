package com.stationmeteo.repository;

import com.stationmeteo.entity.Capteur;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository Spring Data JPA pour les capteurs meteorologiques.
 */
public interface CapteurRepository extends JpaRepository<Capteur, String> {

    @EntityGraph(attributePaths = "emplacement")
    List<Capteur> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "emplacement")
    Optional<Capteur> findWithEmplacementById(String id);

    @EntityGraph(attributePaths = "emplacement")
    List<Capteur> findByActifTrueOrderByIdAsc();

    long countByActifTrue();

    long countByEmplacementId(Long emplacementId);
}
