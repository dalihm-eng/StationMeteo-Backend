package com.stationmeteo.mqtt;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stationmeteo.dto.MqttMeasurementDTO;
import com.stationmeteo.service.MqttService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Traitement des trames JSON recues sur MQTT : parsing, validation et journalisation.
 */
@Component
public class MqttMessageHandler {

    private static final Logger log = LoggerFactory.getLogger(MqttMessageHandler.class);

    private final ObjectMapper objectMapper;
    private final Validator validator;
    private final MqttService mqttService;

    public MqttMessageHandler(ObjectMapper objectMapper, Validator validator, MqttService mqttService) {
        this.objectMapper = objectMapper;
        this.validator = validator;
        this.mqttService = mqttService;
    }

    public void handleRawMessage(String topic, String payload) {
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

        log.info("[MQTT VALIDE] Capteur={} | Temperature={} C | Humidite={}%",
                dto.getSensorId(), dto.getTemperature(), dto.getHumidity());
        mqttService.recordMessage(
                topic,
                dto.getSensorId(),
                payload,
                true,
                String.format("Valide (%.1f °C / %.1f %%)", dto.getTemperature(), dto.getHumidity())
        );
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
