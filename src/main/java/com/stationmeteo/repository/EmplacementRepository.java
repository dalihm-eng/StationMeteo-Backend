package com.stationmeteo.repository;

import com.stationmeteo.entity.Emplacement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Repository Spring Data JPA pour les emplacements physiques.
 */
public interface EmplacementRepository extends JpaRepository<Emplacement, Long> {

    boolean existsByNomIgnoreCase(String nom);

    boolean existsByNomIgnoreCaseAndIdNot(String nom, Long id);

    @Query("SELECT DISTINCT e FROM Emplacement e LEFT JOIN FETCH e.capteurs ORDER BY e.nom ASC")
    List<Emplacement> findAllWithCapteurs();
}
