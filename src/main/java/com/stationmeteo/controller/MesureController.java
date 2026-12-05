package com.stationmeteo.controller;

import com.stationmeteo.entity.Mesure;
import com.stationmeteo.service.CapteurService;
import com.stationmeteo.service.MesureService;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Controleur MVC pour la consultation et le filtrage de l'historique des mesures (Ecran 4).
 */
@Controller
@RequestMapping("/mesures")
public class MesureController {

    private final MesureService mesureService;
    private final CapteurService capteurService;

    public MesureController(MesureService mesureService, CapteurService capteurService) {
        this.mesureService = mesureService;
        this.capteurService = capteurService;
    }

    @GetMapping
    public String historique(
            @RequestParam(required = false) String capteurId,
            @RequestParam(defaultValue = "all") String periode,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin,
            @RequestParam(defaultValue = "horodatage") String sort,
            @RequestParam(defaultValue = "desc") String dir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            Model model) {

        LocalDateTime effectiveDebut = debut;
        LocalDateTime effectiveFin = fin;

        LocalDateTime now = LocalDateTime.now();
        if ("today".equals(periode)) {
            effectiveDebut = LocalDate.now().atStartOfDay();
            effectiveFin = LocalDate.now().atTime(LocalTime.MAX);
        } else if ("24h".equals(periode)) {
            effectiveDebut = now.minusHours(24);
            effectiveFin = now;
        } else if ("7d".equals(periode)) {
            effectiveDebut = now.minusDays(7);
            effectiveFin = now;
        } else if (!"custom".equals(periode)) {
            effectiveDebut = null;
            effectiveFin = null;
        }

        Page<Mesure> mesuresPage = mesureService.rechercherHistorique(
                capteurId, effectiveDebut, effectiveFin, sort, dir, page, size);

        model.addAttribute("activePage", "mesures");
        model.addAttribute("pageTitle", "Historique des Mesures - StationMeteo-Backend");
        model.addAttribute("mesuresPage", mesuresPage);
        model.addAttribute("capteurs", capteurService.findAll());
        model.addAttribute("selectedCapteurId", capteurId != null ? capteurId : "");
        model.addAttribute("periode", periode);
        model.addAttribute("debut", debut);
        model.addAttribute("fin", fin);
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        model.addAttribute("reverseDir", "desc".equalsIgnoreCase(dir) ? "asc" : "desc");
        model.addAttribute("size", size);
        return "mesures/historique";
    }
}
