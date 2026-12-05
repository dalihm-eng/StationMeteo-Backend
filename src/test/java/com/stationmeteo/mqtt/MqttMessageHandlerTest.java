package com.stationmeteo.mqtt;

import com.stationmeteo.entity.Capteur;
import com.stationmeteo.entity.Emplacement;
import com.stationmeteo.repository.CapteurRepository;
import com.stationmeteo.repository.EmplacementRepository;
import com.stationmeteo.repository.MesureRepository;
import com.stationmeteo.service.MqttService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de reception, validation JSON, persistance conditionnelle et console web MQTT.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MqttMessageHandlerTest {

    @Autowired
    private MqttMessageHandler mqttMessageHandler;

    @Autowired
    private MqttService mqttService;

    @Autowired
    private EmplacementRepository emplacementRepository;

    @Autowired
    private CapteurRepository capteurRepository;

    @Autowired
    private MesureRepository mesureRepository;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mqttService.clearMessages();
        mesureRepository.deleteAll();
        capteurRepository.deleteAll();
        emplacementRepository.deleteAll();

        Emplacement serre = emplacementRepository.save(new Emplacement("Serre A1", "Zone test"));
        capteurRepository.save(new Capteur("C01", "Capteur Serre", "Temp/Hum", true, serre));
    }

    @Test
    void shouldAcceptValidJsonForKnownSensorAndRejectInvalidOrUnknown() throws Exception {
        // 1. Message JSON valide pour capteur connu C01
        mqttMessageHandler.handleRawMessage(
                "meteo/capteur/C01/data",
                "{\"sensorId\":\"C01\",\"temperature\":22.5,\"humidity\":65}"
        );

        // 2. JSON mal forme
        mqttMessageHandler.handleRawMessage("meteo/capteur/C02/data", "{invalid-json");

        // 3. Valeurs hors bornes / sensorId vide
        mqttMessageHandler.handleRawMessage(
                "meteo/capteur/C03/data",
                "{\"sensorId\":\"\",\"temperature\":150.0,\"humidity\":-10}"
        );

        // 4. Capteur inconnu C99 -> non enregistre en base
        mqttMessageHandler.handleRawMessage(
                "meteo/capteur/C99/data",
                "{\"sensorId\":\"C99\",\"temperature\":20.0,\"humidity\":50}"
        );

        assertThat(mesureRepository.count()).isEqualTo(1);
        assertThat(mqttService.getMessages()).hasSize(4);
        assertThat(mqttService.getMessages().get(3).valid()).isTrue();
        assertThat(mqttService.getMessages().get(2).valid()).isFalse();
        assertThat(mqttService.getMessages().get(1).valid()).isFalse();
        assertThat(mqttService.getMessages().get(0).valid()).isFalse();

        // Verification affichage dans Console MQTT
        mockMvc.perform(get("/mqtt"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("C01")))
                .andExpect(content().string(containsString("meteo/capteur/+/data")));

        mockMvc.perform(get("/mqtt/messages"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"sensorId\":\"C01\"")));

        // Vidage de la console
        mockMvc.perform(post("/mqtt/vider"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mqtt"));
        assertThat(mqttService.getMessages()).isEmpty();
    }
}
