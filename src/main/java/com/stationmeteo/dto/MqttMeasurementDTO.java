package com.stationmeteo.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * DTO representant une telemesure JSON recue sur MQTT.
 * Exemple attendu : {"sensorId":"C01","temperature":22.5,"humidity":65}
 */
public class MqttMeasurementDTO {

    @NotBlank(message = "Le champ 'sensorId' est obligatoire.")
    private String sensorId;

    @NotNull(message = "Le champ 'temperature' est obligatoire.")
    @DecimalMin(value = "-60.0", message = "La temperature doit etre >= -60.0 C.")
    @DecimalMax(value = "80.0", message = "La temperature doit etre <= 80.0 C.")
    private Double temperature;

    @NotNull(message = "Le champ 'humidity' est obligatoire.")
    @DecimalMin(value = "0.0", message = "L'humidite doit etre >= 0 %.")
    @DecimalMax(value = "100.0", message = "L'humidite doit etre <= 100 %.")
    private Double humidity;

    public MqttMeasurementDTO() {
    }

    public MqttMeasurementDTO(String sensorId, Double temperature, Double humidity) {
        this.sensorId = sensorId;
        this.temperature = temperature;
        this.humidity = humidity;
    }

    public String getSensorId() {
        return sensorId;
    }

    public void setSensorId(String sensorId) {
        this.sensorId = sensorId != null ? sensorId.trim() : null;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public Double getHumidity() {
        return humidity;
    }

    public void setHumidity(Double humidity) {
        this.humidity = humidity;
    }
}
