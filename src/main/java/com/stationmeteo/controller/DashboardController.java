package com.stationmeteo.controller;

import com.stationmeteo.dto.MesureRealtimeDTO;
import com.stationmeteo.entity.Capteur;
import com.stationmeteo.entity.Mesure;
import com.stationmeteo.service.CapteurService;
import com.stationmeteo.service.MesureService;
import com.stationmeteo.service.MqttService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Controleur MVC pour le Dashboard temps reel (Ecran 5 - WebSocket STOMP + Chart.js).
 */
@Controller
public class DashboardController {

    private final CapteurService capteurService;
    private final MesureService mesureService;
    private final MqttService mqttService;

    public DashboardController(
            CapteurService capteurService,
            MesureService mesureService,
            MqttService mqttService) {
        this.capteurService = capteurService;
        this.mesureService = mesureService;
        this.mqttService = mqttService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        long totalCapteurs = capteurService.countAll();
        long capteursActifs = capteurService.countActifs();
        List<Capteur> capteurs = capteurService.findAll();
        Mesure derniereMesure = mesureService.findLatest().orElse(null);

        List<MesureRealtimeDTO> dernieresParCapteur = mesureService.findLatestPerCapteur(capteurs).stream()
                .map(m -> MesureRealtimeDTO.from(m, totalCapteurs, capteursActifs))
                .toList();

        model.addAttribute("activePage", "dashboard");
        model.addAttribute("pageTitle", "Dashboard Temps Réel - StationMeteo-Backend");
        model.addAttribute("totalCapteurs", totalCapteurs);
        model.addAttribute("capteursActifs", capteursActifs);
        model.addAttribute("derniereMesure", derniereMesure);
        model.addAttribute("mqttConnected", mqttService.isConnected());
        model.addAttribute("mqttStatusDetail", mqttService.getStatusDetail());
        model.addAttribute("capteurs", capteurs);
        model.addAttribute("dernieresParCapteur", dernieresParCapteur);
        return "dashboard/dashboard";
    }

    @GetMapping("/api/dashboard/historique")
    @ResponseBody
    public Map<String, Object> historiquePourGraphiques(@RequestParam(required = false) String capteurId) {
        long totalCapteurs = capteurService.countAll();
        long capteursActifs = capteurService.countActifs();

        List<Mesure> recentDesc = new java.util.ArrayList<>(mesureService.findRecent(capteurId));
        Collections.reverse(recentDesc);

        List<MesureRealtimeDTO> series = recentDesc.stream()
                .map(m -> MesureRealtimeDTO.from(m, totalCapteurs, capteursActifs))
                .toList();

        return Map.of(
                "totalCapteurs", totalCapteurs,
                "capteursActifs", capteursActifs,
                "mqttConnected", mqttService.isConnected(),
                "series", series
        );
    }
}
