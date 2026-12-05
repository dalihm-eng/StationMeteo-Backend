package com.stationmeteo.mqtt;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stationmeteo.dto.MesureRealtimeDTO;
import com.stationmeteo.dto.MqttMeasurementDTO;
import com.stationmeteo.service.CapteurService;
import com.stationmeteo.service.MesureService;
import com.stationmeteo.service.MesureService.PersistenceResult;
import com.stationmeteo.service.MqttService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Traitement des trames JSON recues sur MQTT :
 * parsing, validation, persistance JPA et diffusion temps reel via WebSocket STOMP.
 */
@Component
public class MqttMessageHandler {

    private static final Logger log = LoggerFactory.getLogger(MqttMessageHandler.class);

    private final ObjectMapper objectMapper;
    private final Validator validator;
    private final MqttService mqttService;
    private final MesureService mesureService;
    private final CapteurService capteurService;
    private final SimpMessagingTemplate messagingTemplate;

    public MqttMessageHandler(
            ObjectMapper objectMapper,
            Validator validator,
            MqttService mqttService,
            MesureService mesureService,
            CapteurService capteurService,
            SimpMessagingTemplate messagingTemplate) {
        this.objectMapper = objectMapper;
        this.validator = validator;
        this.mqttService = mqttService;
        this.mesureService = mesureService;
        this.capteurService = capteurService;
        this.messagingTemplate = messagingTemplate;
    }

    public void handleRawMessage(String topic, String payload) {
        handleRawMessage(topic, payload, false);
    }

    public void handleRawMessage(String topic, String payload, boolean mqttDuplicate) {
        log.info("[MQTT REÇU] Topic: {} | Payload: {}", topic, payload);

        if (payload == null || payload.isBlank()) {
            log.warn("[MQTT INVALIDE] Payload vide recu sur le topic {}", topic);
            mqttService.recordMessage(topic, extractSensorIdFromTopic(topic), "", false, "Payload JSON vide");
            return;
        }

        MqttMeasurementDTO dto;
        try {
            dto = objectMapper.readValue(payload, MqttMeasurementDTO.class);
        } catch (JsonProcessingException ex) {
            log.warn("[MQTT INVALIDE] JSON mal forme sur {} : {}", topic, ex.getOriginalMessage());
            mqttService.recordMessage(topic, extractSensorIdFromTopic(topic), payload, false, "JSON invalide");
            return;
        }

        if (!isFinite(dto.getTemperature()) || !isFinite(dto.getHumidity())) {
            log.warn("[MQTT INVALIDE] Valeurs numeriques non finies recues : {}", payload);
            mqttService.recordMessage(topic, dto.getSensorId(), payload, false, "Valeurs numeriques invalides");
            return;
        }

        Set<ConstraintViolation<MqttMeasurementDTO>> violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            String errors = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .collect(Collectors.joining(" ; "));
            log.warn("[MQTT INVALIDE] Validation echouee pour {} : {}", dto.getSensorId(), errors);
            mqttService.recordMessage(topic, dto.getSensorId(), payload, false, errors);
            return;
        }

        try {
            PersistenceResult result = mesureService.enregistrerDepuisMqtt(dto, mqttDuplicate);
            if (result.persisted()) {
                MesureRealtimeDTO realtimeDTO = MesureRealtimeDTO.from(
                        result.mesure(),
                        capteurService.countAll(),
                        capteurService.countActifs()
                );
                mqttService.recordMessage(
                        topic,
                        dto.getSensorId(),
                        payload,
                        true,
                        String.format("%.1f °C / %.1f %% - %s", dto.getTemperature(), dto.getHumidity(), result.message())
                );
                messagingTemplate.convertAndSend("/topic/mesures", realtimeDTO);
                log.debug("[WebSocket] Mesure #{} diffusee sur /topic/mesures", realtimeDTO.id());
            } else {
                mqttService.recordMessage(topic, dto.getSensorId(), payload, false, result.message());
            }
        } catch (Exception ex) {
            log.error("[PERSISTANCE ERREUR] Impossible d'enregistrer la mesure MQTT pour {}", dto.getSensorId(), ex);
            mqttService.recordMessage(topic, dto.getSensorId(), payload, false, "Erreur base de données");
        }
    }

    private boolean isFinite(Double value) {
        return value != null && Double.isFinite(value);
    }

    private String extractSensorIdFromTopic(String topic) {
        if (topic == null) {
            return "INCONNU";
        }
        String[] parts = topic.split("/");
        return parts.length >= 3 ? parts[2] : "INCONNU";
    }
}
