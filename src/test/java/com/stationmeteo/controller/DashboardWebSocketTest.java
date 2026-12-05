package com.stationmeteo.controller;

import com.stationmeteo.dto.MesureRealtimeDTO;
import com.stationmeteo.entity.Capteur;
import com.stationmeteo.entity.Emplacement;
import com.stationmeteo.mqtt.MqttMessageHandler;
import com.stationmeteo.repository.CapteurRepository;
import com.stationmeteo.repository.EmplacementRepository;
import com.stationmeteo.repository.MesureRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Tests du Dashboard temps reel, de l'API Chart.js et de la diffusion WebSocket STOMP (Etape 5).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DashboardWebSocketTest {

    @LocalServerPort
    private int port;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MqttMessageHandler mqttMessageHandler;

    @Autowired
    private EmplacementRepository emplacementRepository;

    @Autowired
    private CapteurRepository capteurRepository;

    @Autowired
    private MesureRepository mesureRepository;

    @BeforeEach
    void setup() {
        mesureRepository.deleteAll();
        capteurRepository.deleteAll();
        emplacementRepository.deleteAll();

        Emplacement serre = emplacementRepository.save(new Emplacement("Serre A1", "Zone dashboard"));
        capteurRepository.save(new Capteur("C01", "Capteur Serre", "Temp/Hum", true, serre));
    }

    @Test
    void shouldRenderDashboardAndBroadcastViaStompUnderTwoSeconds() throws Exception {
        // 1. Page Dashboard
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard/dashboard"))
                .andExpect(content().string(containsString("Dashboard Temps Réel")))
                .andExpect(content().string(containsString("dashboard.js")));

        // 2. Connexion WebSocket STOMP reelle vers le serveur embarque
        WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new MappingJackson2MessageConverter());

        CompletableFuture<MesureRealtimeDTO> receivedFuture = new CompletableFuture<>();
        String wsUrl = "ws://localhost:" + port + "/ws-meteo-raw";
        StompSession session = stompClient.connectAsync(wsUrl, new StompSessionHandlerAdapter() {
        }).get(5, TimeUnit.SECONDS);

        session.subscribe("/topic/mesures", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return MesureRealtimeDTO.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                receivedFuture.complete((MesureRealtimeDTO) payload);
            }
        });

        // Laisse un court delai pour finaliser l'abonnement STOMP avant l'envoi MQTT
        Thread.sleep(150);

        // 3. Simulation d'une trame MQTT entrant -> persistance -> diffusion STOMP
        long startNs = System.nanoTime();
        mqttMessageHandler.handleRawMessage(
                "meteo/capteur/C01/data",
                "{\"sensorId\":\"C01\",\"temperature\":24.2,\"humidity\":61.5}"
        );

        MesureRealtimeDTO broadcast = receivedFuture.get(2, TimeUnit.SECONDS);
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs);

        assertThat(broadcast).isNotNull();
        assertThat(broadcast.sensorId()).isEqualTo("C01");
        assertThat(broadcast.temperature()).isEqualTo(24.2);
        assertThat(broadcast.humidite()).isEqualTo(61.5);
        assertThat(elapsedMs).isLessThan(2000L);

        session.disconnect();
        stompClient.stop();

        // 4. API JSON utilisee par Chart.js
        mockMvc.perform(get("/api/dashboard/historique").param("capteurId", "C01"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("24.2")));
    }
}
