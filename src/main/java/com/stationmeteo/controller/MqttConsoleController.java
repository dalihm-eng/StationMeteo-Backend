package com.stationmeteo.controller;

import com.stationmeteo.service.MqttService;
import com.stationmeteo.service.MqttService.MqttConsoleEntry;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.Map;

/**
 * Controleur MVC pour la Console de suivi des flux MQTT bruts (Ecran 3).
 */
@Controller
@RequestMapping("/mqtt")
public class MqttConsoleController {

    private final MqttService mqttService;

    public MqttConsoleController(MqttService mqttService) {
        this.mqttService = mqttService;
    }

    @GetMapping
    public String console(Model model) {
        model.addAttribute("activePage", "mqtt");
        model.addAttribute("pageTitle", "Console MQTT - StationMeteo-Backend");
        model.addAttribute("mqttConnected", mqttService.isConnected());
        model.addAttribute("mqttStatusDetail", mqttService.getStatusDetail());
        model.addAttribute("brokerUrl", mqttService.getBrokerUrl());
        model.addAttribute("subscribedTopic", mqttService.getSubscribedTopic());
        model.addAttribute("messages", mqttService.getMessages());
        return "mqtt/console";
    }

    @GetMapping("/messages")
    @ResponseBody
    public Map<String, Object> messagesJson() {
        List<MqttConsoleEntry> entries = mqttService.getMessages();
        return Map.of(
                "connected", mqttService.isConnected(),
                "statusDetail", mqttService.getStatusDetail(),
                "topic", mqttService.getSubscribedTopic(),
                "messages", entries
        );
    }

    @PostMapping("/vider")
    public String viderConsole() {
        mqttService.clearMessages();
        return "redirect:/mqtt";
    }
}
