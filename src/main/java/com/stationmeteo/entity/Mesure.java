package com.stationmeteo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Entite representant une mesure meteorologique horodatee produite par un capteur.
 */
@Entity
@Table(
        name = "mesure",
        indexes = {
                @Index(name = "idx_mesure_capteur_horodatage", columnList = "capteur_id, horodatage DESC"),
                @Index(name = "idx_mesure_horodatage", columnList = "horodatage DESC")
        }
)
public class Mesure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime horodatage;

    @Column(nullable = false)
    private Double temperature;

    @Column(nullable = false)
    private Double humidite;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "capteur_id", nullable = false)
    private Capteur capteur;

    public Mesure() {
    }

    public Mesure(LocalDateTime horodatage, Double temperature, Double humidite, Capteur capteur) {
        this.horodatage = horodatage;
        this.temperature = temperature;
        this.humidite = humidite;
        this.capteur = capteur;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getHorodatage() {
        return horodatage;
    }

    public void setHorodatage(LocalDateTime horodatage) {
        this.horodatage = horodatage;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public Double getHumidite() {
        return humidite;
    }

    public void setHumidite(Double humidite) {
        this.humidite = humidite;
    }

    public Capteur getCapteur() {
        return capteur;
    }

    public void setCapteur(Capteur capteur) {
        this.capteur = capteur;
    }
}
