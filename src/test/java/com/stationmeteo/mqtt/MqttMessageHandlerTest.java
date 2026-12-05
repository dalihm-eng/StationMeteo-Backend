package com.stationmeteo.mqtt;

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
 * Tests de reception, validation JSON et console web MQTT (Etape 3).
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
    private MockMvc mockMvc;

    @BeforeEach
    void resetConsole() {
        mqttService.clearMessages();
    }

    @Test
    void shouldAcceptValidJsonAndRejectInvalidMessages() throws Exception {
        // 1. Message JSON valide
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

        assertThat(mqttService.getMessages()).hasSize(3);
        assertThat(mqttService.getMessages().get(2).valid()).isTrue();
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
