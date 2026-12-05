package com.stationmeteo.service;

import com.stationmeteo.dto.MqttMeasurementDTO;
import com.stationmeteo.entity.Capteur;
import com.stationmeteo.entity.Mesure;
import com.stationmeteo.repository.CapteurRepository;
import com.stationmeteo.repository.MesureRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Service de persistance et de recherche des mesures meteorologiques.
 */
@Service
@Transactional(readOnly = true)
public class MesureService {

    private static final Logger log = LoggerFactory.getLogger(MesureService.class);
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("horodatage", "temperature", "humidite", "capteur.id");

    private final MesureRepository mesureRepository;
    private final CapteurRepository capteurRepository;

    public MesureService(MesureRepository mesureRepository, CapteurRepository capteurRepository) {
        this.mesureRepository = mesureRepository;
        this.capteurRepository = capteurRepository;
    }

    /**
     * Valide l'existence et l'etat du capteur puis enregistre la mesure en base.
     */
    @Transactional
    public PersistenceResult enregistrerDepuisMqtt(MqttMeasurementDTO dto, boolean mqttDuplicateFlag) {
        if (mqttDuplicateFlag) {
            log.warn("[PERSISTANCE] Doublon MQTT (flag duplicate) ignore pour capteur={}", dto.getSensorId());
            return PersistenceResult.rejected("Doublon MQTT ignoré");
        }

        Optional<Capteur> capteurOpt = capteurRepository.findWithEmplacementById(dto.getSensorId());
        if (capteurOpt.isEmpty()) {
            log.warn("[PERSISTANCE] Mesure rejetee : capteur inconnu '{}'", dto.getSensorId());
            return PersistenceResult.rejected("Capteur inconnu : " + dto.getSensorId());
        }

        Capteur capteur = capteurOpt.get();
        if (!capteur.isActif()) {
            log.warn("[PERSISTANCE] Mesure rejetee : capteur '{}' inactif", capteur.getId());
            return PersistenceResult.rejected("Capteur inactif : " + capteur.getId());
        }

        LocalDateTime now = LocalDateTime.now();
        boolean recentDuplicate = mesureRepository.existsRecentDuplicate(
                capteur.getId(),
                now.minusNanos(500_000_000L),
                dto.getTemperature(),
                dto.getHumidity()
        );
        if (recentDuplicate) {
            log.warn("[PERSISTANCE] Mesure dupliquee ignoree (<500ms) pour {}", capteur.getId());
            return PersistenceResult.rejected("Doublon récent ignoré");
        }

        Mesure mesure = new Mesure(now, dto.getTemperature(), dto.getHumidity(), capteur);
        Mesure saved = mesureRepository.save(mesure);
        log.info("[PERSISTANCE] Mesure #{} enregistree -> capteur={}, T={} C, H={}%",
                saved.getId(), capteur.getId(), saved.getTemperature(), saved.getHumidite());
        return PersistenceResult.saved(saved);
    }

    /**
     * Recherche paginee et triee avec filtres optionnels par capteur et par periode.
     */
    public Page<Mesure> rechercherHistorique(
            String capteurId,
            LocalDateTime debut,
            LocalDateTime fin,
            String sortField,
            String sortDir,
            int page,
            int size) {
        String safeField = ALLOWED_SORT_FIELDS.contains(sortField) ? sortField : "horodatage";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 5), 100);

        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, safeField));

        Specification<Mesure> spec = (root, query, cb) -> {
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                var capteurFetch = root.fetch("capteur", JoinType.INNER);
                capteurFetch.fetch("emplacement", JoinType.LEFT);
            }
            List<Predicate> predicates = new ArrayList<>();
            if (capteurId != null && !capteurId.isBlank()) {
                predicates.add(cb.equal(root.get("capteur").get("id"), capteurId.trim()));
            }
            if (debut != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("horodatage"), debut));
            }
            if (fin != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("horodatage"), fin));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return mesureRepository.findAll(spec, pageable);
    }

    public Optional<Mesure> findLatest() {
        return mesureRepository.findTop1ByOrderByHorodatageDesc();
    }

    public List<Mesure> findRecent(String capteurId) {
        if (capteurId != null && !capteurId.isBlank()) {
            return mesureRepository.findTop30ByCapteurIdOrderByHorodatageDesc(capteurId);
        }
        return mesureRepository.findTop20ByOrderByHorodatageDesc();
    }

    public List<Mesure> findLatestPerCapteur(List<Capteur> capteurs) {
        List<Mesure> latest = new ArrayList<>();
        for (Capteur c : capteurs) {
            mesureRepository.findTop1ByCapteurIdOrderByHorodatageDesc(c.getId()).ifPresent(latest::add);
        }
        return latest;
    }

    public record PersistenceResult(boolean persisted, String message, Mesure mesure) {
        public static PersistenceResult saved(Mesure mesure) {
            return new PersistenceResult(true, "Enregistrée en base (#" + mesure.getId() + ")", mesure);
        }

        public static PersistenceResult rejected(String reason) {
            return new PersistenceResult(false, reason, null);
        }
    }
}
