package com.stationmeteo.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Configuration explicite des Beans fondamentaux de l'application (Etape 1).
 * Demontre l'enregistrement de Beans geres par le conteneur IoC de Spring.
 */
@Configuration
public class AppConfig {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    /**
     * Bean explicite #1 : informations institutionnelles de la station.
     */
    @Bean
    public StationProperties stationProperties(
            @Value("${station.nom:StationMeteo-Backend}") String nom,
            @Value("${station.version:1.0.0}") String version,
            @Value("${station.description:Plateforme centralisee de supervision environnementale IoT}") String description,
            @Value("${station.message-bienvenue:Bienvenue sur la Plateforme de Supervision Environnementale}") String messageBienvenue) {
        StationProperties properties = new StationProperties(nom, version, description, messageBienvenue);
        log.info("[IoC] Bean explicite 'stationProperties' initialise -> {} v{}", nom, version);
        return properties;
    }

    /**
     * Bean explicite #2 : fournisseur d'horodatage formate pour la plateforme.
     */
    @Bean
    public SystemClockBean systemClockBean() {
        SystemClockBean clockBean = new SystemClockBean();
        log.info("[IoC] Bean explicite 'systemClockBean' initialise -> heure de demarrage : {}", clockBean.getFormattedNow());
        return clockBean;
    }

    /**
     * Classe de proprietes metier geree comme Bean Spring.
     */
    public static class StationProperties {
        private final String nom;
        private final String version;
        private final String description;
        private final String messageBienvenue;

        public StationProperties(String nom, String version, String description, String messageBienvenue) {
            this.nom = nom;
            this.version = version;
            this.description = description;
            this.messageBienvenue = messageBienvenue;
        }

        public String getNom() {
            return nom;
        }

        public String getVersion() {
            return version;
        }

        public String getDescription() {
            return description;
        }

        public String getMessageBienvenue() {
            return messageBienvenue;
        }
    }

    /**
     * Bean utilitaire fournissant la date et l'heure courantes formatees en francais.
     */
    public static class SystemClockBean {
        private static final DateTimeFormatter FRENCH_FORMATTER =
                DateTimeFormatter.ofPattern("EEEE dd MMMM yyyy - HH:mm:ss", Locale.FRENCH);
        private final LocalDateTime startupTime = LocalDateTime.now();

        @PostConstruct
        public void init() {
            log.info("[IoC] SystemClockBean pret a fournir l'horodatage temps reel.");
        }

        public LocalDateTime getNow() {
            return LocalDateTime.now();
        }

        public String getFormattedNow() {
            return LocalDateTime.now().format(FRENCH_FORMATTER);
        }

        public String getFormattedStartupTime() {
            return startupTime.format(FRENCH_FORMATTER);
        }
    }
}
