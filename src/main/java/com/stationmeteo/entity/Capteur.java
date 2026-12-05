package com.stationmeteo.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * Entite representant un capteur meteorologique identifie par un code metier unique (ex: C01).
 */
@Entity
@Table(name = "capteur")
public class Capteur {

    @Id
    @NotBlank(message = "L'identifiant du capteur est obligatoire.")
    @Pattern(
            regexp = "^[A-Za-z0-9_-]{2,20}$",
            message = "L'identifiant doit contenir entre 2 et 20 caracteres alphanumeriques (lettres, chiffres, - ou _)."
    )
    @Column(length = 20, nullable = false)
    private String id;

    @NotBlank(message = "Le nom du capteur est obligatoire.")
    @Size(max = 100, message = "Le nom ne doit pas depasser 100 caracteres.")
    @Column(nullable = false, length = 100)
    private String nom;

    @NotBlank(message = "Le type du capteur est obligatoire.")
    @Size(max = 50, message = "Le type ne doit pas depasser 50 caracteres.")
    @Column(nullable = false, length = 50)
    private String type;

    @Column(nullable = false)
    private boolean actif = true;

    @NotNull(message = "L'emplacement est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "emplacement_id", nullable = false)
    private Emplacement emplacement;

    @OneToMany(mappedBy = "capteur", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private List<Mesure> mesures = new ArrayList<>();

    public Capteur() {
    }

    public Capteur(String id, String nom, String type, boolean actif, Emplacement emplacement) {
        this.id = id;
        this.nom = nom;
        this.type = type;
        this.actif = actif;
        this.emplacement = emplacement;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id != null ? id.trim() : null;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom != null ? nom.trim() : null;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type != null ? type.trim() : null;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public Emplacement getEmplacement() {
        return emplacement;
    }

    public void setEmplacement(Emplacement emplacement) {
        this.emplacement = emplacement;
    }
}
