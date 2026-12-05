package com.stationmeteo.controller;

import com.stationmeteo.entity.Capteur;
import com.stationmeteo.exception.BusinessRuleException;
import com.stationmeteo.service.CapteurService;
import com.stationmeteo.service.EmplacementService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Controleur Spring MVC pour le CRUD et la supervision des capteurs (Ecran 2).
 */
@Controller
@RequestMapping("/capteurs")
public class CapteurController {

    private static final List<String> TYPES_CAPTEURS = List.of("Temp/Hum", "Température", "Humidité", "Station Complète");

    private final CapteurService capteurService;
    private final EmplacementService emplacementService;

    public CapteurController(CapteurService capteurService, EmplacementService emplacementService) {
        this.capteurService = capteurService;
        this.emplacementService = emplacementService;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("activePage", "capteurs");
        model.addAttribute("pageTitle", "Gestion des Capteurs - StationMeteo-Backend");
        model.addAttribute("capteurs", capteurService.findAll());
        return "capteurs/liste";
    }

    @GetMapping("/{id}")
    public String consulter(@PathVariable String id, Model model) {
        Capteur capteur = capteurService.findById(id);
        model.addAttribute("activePage", "capteurs");
        model.addAttribute("pageTitle", "Détail Capteur " + capteur.getId() + " - StationMeteo-Backend");
        model.addAttribute("capteur", capteur);
        return "capteurs/detail";
    }

    @GetMapping("/nouveau")
    public String nouveauForm(Model model) {
        Capteur capteur = new Capteur();
        capteur.setActif(true);
        prepareFormModel(model, capteur, false, "Nouveau Capteur - StationMeteo-Backend");
        return "capteurs/formulaire";
    }

    @PostMapping("/enregistrer")
    public String enregistrer(
            @Valid @ModelAttribute("capteur") Capteur capteur,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                capteurService.create(capteur);
                redirectAttributes.addFlashAttribute("successMessage",
                        "Capteur '" + capteur.getId() + "' créé avec succès.");
                return "redirect:/capteurs";
            } catch (BusinessRuleException ex) {
                bindingResult.rejectValue("id", "duplicate", ex.getMessage());
            }
        }
        prepareFormModel(model, capteur, false, "Nouveau Capteur - StationMeteo-Backend");
        return "capteurs/formulaire";
    }

    @GetMapping("/modifier/{id}")
    public String modifierForm(@PathVariable String id, Model model) {
        Capteur capteur = capteurService.findById(id);
        prepareFormModel(model, capteur, true, "Modifier Capteur " + id + " - StationMeteo-Backend");
        return "capteurs/formulaire";
    }

    @PostMapping("/modifier/{id}")
    public String modifier(
            @PathVariable String id,
            @Valid @ModelAttribute("capteur") Capteur capteur,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        capteur.setId(id);
        if (!bindingResult.hasErrors()) {
            try {
                capteurService.update(id, capteur);
                redirectAttributes.addFlashAttribute("successMessage",
                        "Capteur '" + id + "' mis à jour avec succès.");
                return "redirect:/capteurs";
            } catch (BusinessRuleException ex) {
                bindingResult.rejectValue("emplacement", "invalid", ex.getMessage());
            }
        }
        prepareFormModel(model, capteur, true, "Modifier Capteur " + id + " - StationMeteo-Backend");
        return "capteurs/formulaire";
    }

    @PostMapping("/{id}/toggle")
    public String toggleStatut(@PathVariable String id, RedirectAttributes redirectAttributes) {
        Capteur updated = capteurService.toggleActif(id);
        String etat = updated.isActif() ? "activé" : "désactivé";
        redirectAttributes.addFlashAttribute("successMessage",
                "Capteur '" + updated.getId() + "' " + etat + ".");
        return "redirect:/capteurs";
    }

    @PostMapping("/supprimer/{id}")
    public String supprimer(@PathVariable String id, RedirectAttributes redirectAttributes) {
        capteurService.delete(id);
        redirectAttributes.addFlashAttribute("successMessage",
                "Capteur '" + id + "' supprimé avec succès.");
        return "redirect:/capteurs";
    }

    private void prepareFormModel(Model model, Capteur capteur, boolean modeEdition, String pageTitle) {
        model.addAttribute("activePage", "capteurs");
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("capteur", capteur);
        model.addAttribute("modeEdition", modeEdition);
        model.addAttribute("emplacements", emplacementService.findAll());
        model.addAttribute("typesCapteurs", TYPES_CAPTEURS);
    }
}
