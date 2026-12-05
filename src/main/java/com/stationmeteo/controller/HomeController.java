package com.stationmeteo.controller;

import com.stationmeteo.config.AppConfig.SystemClockBean;
import com.stationmeteo.service.CapteurService;
import com.stationmeteo.service.EmplacementService;
import com.stationmeteo.service.MqttService;
import com.stationmeteo.service.StationOverviewService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controleur MVC principal gerant la page d'accueil (Ecran 1).
 * Demontre a la fois l'injection par constructeur et l'injection par setter.
 */
@Controller
public class HomeController {

    private static final Logger log = LoggerFactory.getLogger(HomeController.class);

    private final StationOverviewService stationOverviewService;
    private final CapteurService capteurService;
    private final EmplacementService emplacementService;
    private final MqttService mqttService;
    private SystemClockBean systemClockBean;

    /**
     * Injection par constructeur des services metiers.
     */
    public HomeController(
            StationOverviewService stationOverviewService,
            CapteurService capteurService,
            EmplacementService emplacementService,
            MqttService mqttService) {
        this.stationOverviewService = stationOverviewService;
        this.capteurService = capteurService;
        this.emplacementService = emplacementService;
        this.mqttService = mqttService;
        log.info("[DI - Constructeur] Services metiers injectes dans HomeController.");
    }

    /**
     * Injection par setter du Bean d'horloge systeme (exigence explicite Etape 1).
     */
    @Autowired
    public void setSystemClockBean(SystemClockBean systemClockBean) {
        this.systemClockBean = systemClockBean;
        log.info("[DI - Setter] SystemClockBean injecte par setter dans HomeController.");
    }

    @GetMapping({"/", "/accueil"})
    public String home(Model model) {
        var props = stationOverviewService.getStationProperties();
        model.addAttribute("activePage", "home");
        model.addAttribute("pageTitle", "Accueil - " + props.getNom());
        model.addAttribute("stationNom", props.getNom());
        model.addAttribute("stationVersion", props.getVersion());
        model.addAttribute("stationDescription", props.getDescription());
        model.addAttribute("messageBienvenue", props.getMessageBienvenue());
        model.addAttribute("dateHeureCourante", systemClockBean.getFormattedNow());
        model.addAttribute("heureDemarrage", systemClockBean.getFormattedStartupTime());
        model.addAttribute("javaVersion", stationOverviewService.getJavaVersion());
        model.addAttribute("totalCapteurs", capteurService.countAll());
        model.addAttribute("capteursActifs", capteurService.countActifs());
        model.addAttribute("totalEmplacements", emplacementService.count());
        model.addAttribute("mqttConnected", mqttService.isConnected());
        model.addAttribute("mqttStatusDetail", mqttService.getStatusDetail());
        model.addAttribute("mqttTopic", mqttService.getSubscribedTopic());
        return "home";
    }
}
