package com.stationmeteo.controller;

import com.stationmeteo.entity.Emplacement;
import com.stationmeteo.exception.BusinessRuleException;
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

/**
 * Controleur Spring MVC pour le CRUD des emplacements physiques.
 */
@Controller
@RequestMapping("/emplacements")
public class EmplacementController {

    private final EmplacementService emplacementService;

    public EmplacementController(EmplacementService emplacementService) {
        this.emplacementService = emplacementService;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("activePage", "emplacements");
        model.addAttribute("pageTitle", "Emplacements - StationMeteo-Backend");
        model.addAttribute("emplacements", emplacementService.findAll());
        return "emplacements/liste";
    }

    @GetMapping("/nouveau")
    public String nouveauForm(Model model) {
        model.addAttribute("activePage", "emplacements");
        model.addAttribute("pageTitle", "Nouvel Emplacement - StationMeteo-Backend");
        model.addAttribute("emplacement", new Emplacement());
        model.addAttribute("modeEdition", false);
        return "emplacements/formulaire";
    }

    @PostMapping("/enregistrer")
    public String enregistrer(
            @Valid @ModelAttribute("emplacement") Emplacement emplacement,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                emplacementService.create(emplacement);
                redirectAttributes.addFlashAttribute("successMessage",
                        "Emplacement '" + emplacement.getNom() + "' créé avec succès.");
                return "redirect:/emplacements";
            } catch (BusinessRuleException ex) {
                bindingResult.rejectValue("nom", "duplicate", ex.getMessage());
            }
        }
        model.addAttribute("activePage", "emplacements");
        model.addAttribute("pageTitle", "Nouvel Emplacement - StationMeteo-Backend");
        model.addAttribute("modeEdition", false);
        return "emplacements/formulaire";
    }

    @GetMapping("/modifier/{id}")
    public String modifierForm(@PathVariable Long id, Model model) {
        Emplacement emplacement = emplacementService.findById(id);
        model.addAttribute("activePage", "emplacements");
        model.addAttribute("pageTitle", "Modifier Emplacement - StationMeteo-Backend");
        model.addAttribute("emplacement", emplacement);
        model.addAttribute("modeEdition", true);
        return "emplacements/formulaire";
    }

    @PostMapping("/modifier/{id}")
    public String modifier(
            @PathVariable Long id,
            @Valid @ModelAttribute("emplacement") Emplacement emplacement,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        emplacement.setId(id);
        if (!bindingResult.hasErrors()) {
            try {
                emplacementService.update(id, emplacement);
                redirectAttributes.addFlashAttribute("successMessage",
                        "Emplacement '" + emplacement.getNom() + "' mis à jour avec succès.");
                return "redirect:/emplacements";
            } catch (BusinessRuleException ex) {
                bindingResult.rejectValue("nom", "duplicate", ex.getMessage());
            }
        }
        model.addAttribute("activePage", "emplacements");
        model.addAttribute("pageTitle", "Modifier Emplacement - StationMeteo-Backend");
        model.addAttribute("modeEdition", true);
        return "emplacements/formulaire";
    }

    @PostMapping("/supprimer/{id}")
    public String supprimer(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            emplacementService.delete(id);
            redirectAttributes.addFlashAttribute("successMessage", "Emplacement supprimé avec succès.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/emplacements";
    }
}
