package com.stationmeteo.service;

import com.stationmeteo.entity.Capteur;
import com.stationmeteo.entity.Emplacement;
import com.stationmeteo.exception.BusinessRuleException;
import com.stationmeteo.exception.ResourceNotFoundException;
import com.stationmeteo.repository.CapteurRepository;
import com.stationmeteo.repository.EmplacementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service metier pour la gestion du parc de capteurs meteorologiques.
 */
@Service
@Transactional(readOnly = true)
public class CapteurService {

    private final CapteurRepository capteurRepository;
    private final EmplacementRepository emplacementRepository;

    public CapteurService(CapteurRepository capteurRepository, EmplacementRepository emplacementRepository) {
        this.capteurRepository = capteurRepository;
        this.emplacementRepository = emplacementRepository;
    }

    public List<Capteur> findAll() {
        return capteurRepository.findAllByOrderByIdAsc();
    }

    public long countAll() {
        return capteurRepository.count();
    }

    public long countActifs() {
        return capteurRepository.countByActifTrue();
    }

    public Capteur findById(String id) {
        return capteurRepository.findWithEmplacementById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Capteur introuvable avec l'identifiant : " + id));
    }

    @Transactional
    public Capteur create(Capteur capteur) {
        if (capteurRepository.existsById(capteur.getId())) {
            throw new BusinessRuleException("Un capteur avec l'identifiant '" + capteur.getId() + "' existe déjà.");
        }
        Emplacement emplacement = resolveEmplacement(capteur.getEmplacement());
        capteur.setEmplacement(emplacement);
        return capteurRepository.save(capteur);
    }

    @Transactional
    public Capteur update(String id, Capteur form) {
        Capteur existing = findById(id);
        Emplacement emplacement = resolveEmplacement(form.getEmplacement());
        existing.setNom(form.getNom());
        existing.setType(form.getType());
        existing.setActif(form.isActif());
        existing.setEmplacement(emplacement);
        return capteurRepository.save(existing);
    }

    @Transactional
    public Capteur toggleActif(String id) {
        Capteur existing = findById(id);
        existing.setActif(!existing.isActif());
        return capteurRepository.save(existing);
    }

    @Transactional
    public void delete(String id) {
        Capteur existing = findById(id);
        capteurRepository.delete(existing);
    }

    private Emplacement resolveEmplacement(Emplacement ref) {
        if (ref == null || ref.getId() == null) {
            throw new BusinessRuleException("L'emplacement est obligatoire.");
        }
        return emplacementRepository.findById(ref.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Emplacement introuvable : " + ref.getId()));
    }
}
