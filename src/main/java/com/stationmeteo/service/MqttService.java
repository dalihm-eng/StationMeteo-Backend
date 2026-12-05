package com.stationmeteo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Service gerant l'etat de la connexion MQTT et le tampon de messages pour la console web.
 */
@Service
public class MqttService {

    private static final int MAX_CONSOLE_ENTRIES = 200;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final Deque<MqttConsoleEntry> messages = new ConcurrentLinkedDeque<>();

    @Value("${mqtt.broker-url:tcp://localhost:1883}")
    private String brokerUrl;

    @Value("${mqtt.topic:meteo/capteur/+/data}")
    private String subscribedTopic;

    @Value("${mqtt.enabled:true}")
    private boolean mqttEnabled;

    private volatile boolean connected = false;
    private volatile String statusDetail = "Initialisation...";

    public void recordMessage(String topic, String sensorId, String payload, boolean valid, String info) {
        MqttConsoleEntry entry = new MqttConsoleEntry(
                LocalDateTime.now().format(TIME_FORMATTER),
                topic,
                sensorId != null ? sensorId : "INCONNU",
                payload,
                valid,
                info
        );
        messages.addFirst(entry);
        while (messages.size() > MAX_CONSOLE_ENTRIES) {
            messages.pollLast();
        }
    }

    public List<MqttConsoleEntry> getMessages() {
        return new ArrayList<>(messages);
    }

    public void clearMessages() {
        messages.clear();
    }

    public boolean isConnected() {
        return connected;
    }

    public void setConnected(boolean connected, String statusDetail) {
        this.connected = connected;
        this.statusDetail = statusDetail;
    }

    public String getStatusDetail() {
        if (!mqttEnabled) {
            return "Client MQTT desactive (profil test)";
        }
        return statusDetail;
    }

    public String getBrokerUrl() {
        return brokerUrl;
    }

    public String getSubscribedTopic() {
        return subscribedTopic;
    }

    /**
     * Entree immuable affichee dans la Console MQTT web.
     */
    public record MqttConsoleEntry(
            String receivedAt,
            String topic,
            String sensorId,
            String payload,
            boolean valid,
            String info
    ) {
    }
}
