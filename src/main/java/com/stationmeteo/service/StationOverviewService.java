package com.stationmeteo.service;

import com.stationmeteo.config.AppConfig.StationProperties;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Service de presentation generale de la station.
 * Demontre l'injection de dependances par CONSTRUCTEUR du Bean 'stationProperties'.
 */
@Service
public class StationOverviewService {

    private static final Logger log = LoggerFactory.getLogger(StationOverviewService.class);

    private final StationProperties stationProperties;

    /**
     * Injection par constructeur (recommandee pour les dependances obligatoires).
     */
    public StationOverviewService(StationProperties stationProperties) {
        this.stationProperties = stationProperties;
        log.info("[DI - Constructeur] StationProperties injecte dans StationOverviewService.");
    }

    @PostConstruct
    public void logInitialization() {
        log.info("[IoC] StationOverviewService initialise pour '{}' (v{}).",
                stationProperties.getNom(), stationProperties.getVersion());
    }

    public StationProperties getStationProperties() {
        return stationProperties;
    }

    public String getJavaVersion() {
        return System.getProperty("java.version");
    }
}
