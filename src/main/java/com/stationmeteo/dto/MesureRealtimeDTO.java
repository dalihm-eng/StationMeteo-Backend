package com.stationmeteo.dto;

import com.stationmeteo.entity.Mesure;

import java.time.format.DateTimeFormatter;

/**
 * DTO diffuse via WebSocket STOMP (/topic/mesures) des qu'une mesure valide est persistee.
 */
public record MesureRealtimeDTO(
        Long id,
        String sensorId,
        String sensorName,
        String emplacement,
        String horodatage,
        String horodatageComplet,
        Double temperature,
        Double humidite,
        long totalCapteurs,
        long capteursActifs
) {
    private static final DateTimeFormatter SHORT_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter FULL_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    public static MesureRealtimeDTO from(Mesure mesure, long totalCapteurs, long capteursActifs) {
        var capteur = mesure.getCapteur();
        String emp = capteur.getEmplacement() != null ? capteur.getEmplacement().getNom() : "-";
        return new MesureRealtimeDTO(
                mesure.getId(),
                capteur.getId(),
                capteur.getNom(),
                emp,
                mesure.getHorodatage().format(SHORT_FMT),
                mesure.getHorodatage().format(FULL_FMT),
                mesure.getTemperature(),
                mesure.getHumidite(),
                totalCapteurs,
                capteursActifs
        );
    }
}
