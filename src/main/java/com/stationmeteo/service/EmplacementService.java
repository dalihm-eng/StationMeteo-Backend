package com.stationmeteo.service;

import com.stationmeteo.entity.Emplacement;
import com.stationmeteo.exception.BusinessRuleException;
import com.stationmeteo.exception.ResourceNotFoundException;
import com.stationmeteo.repository.CapteurRepository;
import com.stationmeteo.repository.EmplacementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service metier pour la gestion des emplacements physiques.
 */
@Service
@Transactional(readOnly = true)
public class EmplacementService {

    private final EmplacementRepository emplacementRepository;
    private final CapteurRepository capteurRepository;

    public EmplacementService(EmplacementRepository emplacementRepository, CapteurRepository capteurRepository) {
        this.emplacementRepository = emplacementRepository;
        this.capteurRepository = capteurRepository;
    }

    public List<Emplacement> findAll() {
        return emplacementRepository.findAllWithCapteurs();
    }

    public long count() {
        return emplacementRepository.count();
    }

    public Emplacement findById(Long id) {
        return emplacementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Emplacement introuvable avec l'identifiant : " + id));
    }

    @Transactional
    public Emplacement create(Emplacement emplacement) {
        if (emplacementRepository.existsByNomIgnoreCase(emplacement.getNom())) {
            throw new BusinessRuleException("Un emplacement portant le nom '" + emplacement.getNom() + "' existe déjà.");
        }
        return emplacementRepository.save(emplacement);
    }

    @Transactional
    public Emplacement update(Long id, Emplacement form) {
        Emplacement existing = findById(id);
        if (emplacementRepository.existsByNomIgnoreCaseAndIdNot(form.getNom(), id)) {
            throw new BusinessRuleException("Un autre emplacement porte déjà le nom '" + form.getNom() + "'.");
        }
        existing.setNom(form.getNom());
        existing.setDescription(form.getDescription());
        return emplacementRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        Emplacement existing = findById(id);
        long nbCapteurs = capteurRepository.countByEmplacementId(id);
        if (nbCapteurs > 0) {
            throw new BusinessRuleException(
                    "Impossible de supprimer l'emplacement '" + existing.getNom() + "' : "
                            + nbCapteurs + " capteur(s) y sont encore rattachés.");
        }
        emplacementRepository.delete(existing);
    }
}
