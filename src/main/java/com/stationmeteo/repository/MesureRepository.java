package com.stationmeteo.repository;

import com.stationmeteo.entity.Mesure;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository Spring Data JPA pour les mesures meteorologiques.
 */
public interface MesureRepository extends JpaRepository<Mesure, Long>, JpaSpecificationExecutor<Mesure> {

    @EntityGraph(attributePaths = {"capteur", "capteur.emplacement"})
    Page<Mesure> findByCapteurIdOrderByHorodatageDesc(String capteurId, Pageable pageable);

    @EntityGraph(attributePaths = {"capteur", "capteur.emplacement"})
    Page<Mesure> findByHorodatageBetweenOrderByHorodatageDesc(
            LocalDateTime debut,
            LocalDateTime fin,
            Pageable pageable);

    @EntityGraph(attributePaths = {"capteur", "capteur.emplacement"})
    List<Mesure> findTop20ByOrderByHorodatageDesc();

    @EntityGraph(attributePaths = {"capteur", "capteur.emplacement"})
    List<Mesure> findTop30ByCapteurIdOrderByHorodatageDesc(String capteurId);

    @EntityGraph(attributePaths = {"capteur", "capteur.emplacement"})
    Optional<Mesure> findTop1ByOrderByHorodatageDesc();

    @EntityGraph(attributePaths = {"capteur", "capteur.emplacement"})
    Optional<Mesure> findTop1ByCapteurIdOrderByHorodatageDesc(String capteurId);

    @Query("""
            SELECT COUNT(m) > 0 FROM Mesure m
            WHERE m.capteur.id = :capteurId
              AND m.horodatage >= :since
              AND m.temperature = :temperature
              AND m.humidite = :humidite
            """)
    boolean existsRecentDuplicate(
            @Param("capteurId") String capteurId,
            @Param("since") LocalDateTime since,
            @Param("temperature") Double temperature,
            @Param("humidite") Double humidite);
}
