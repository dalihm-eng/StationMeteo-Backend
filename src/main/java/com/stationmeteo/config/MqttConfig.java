package com.stationmeteo.config;

import com.stationmeteo.service.MqttService;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.core.MessageProducer;
import org.springframework.integration.mqtt.core.DefaultMqttPahoClientFactory;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;
import org.springframework.integration.mqtt.event.MqttConnectionFailedEvent;
import org.springframework.integration.mqtt.event.MqttSubscribedEvent;
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter;
import org.springframework.integration.mqtt.support.DefaultPahoMessageConverter;
import org.springframework.messaging.MessageChannel;

import java.util.UUID;

/**
 * Configuration du client MQTT via Spring Integration MQTT (Etape 3).
 */
@Configuration
public class MqttConfig {

    private static final Logger log = LoggerFactory.getLogger(MqttConfig.class);

    private final MqttService mqttService;

    public MqttConfig(MqttService mqttService) {
        this.mqttService = mqttService;
    }

    @Bean
    public MessageChannel mqttInputChannel() {
        return new DirectChannel();
    }

    @Bean
    @ConditionalOnProperty(name = "mqtt.enabled", havingValue = "true", matchIfMissing = true)
    public MqttPahoClientFactory mqttClientFactory(
            @Value("${mqtt.broker-url:tcp://localhost:1883}") String brokerUrl) {
        DefaultMqttPahoClientFactory factory = new DefaultMqttPahoClientFactory();
        MqttConnectOptions options = new MqttConnectOptions();
        options.setServerURIs(new String[]{brokerUrl});
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(10);
        factory.setConnectionOptions(options);
        log.info("[MQTT] MqttPahoClientFactory configure pour le broker : {}", brokerUrl);
        return factory;
    }

    @Bean
    @ConditionalOnProperty(name = "mqtt.enabled", havingValue = "true", matchIfMissing = true)
    public MessageProducer mqttInbound(
            MqttPahoClientFactory mqttClientFactory,
            @Value("${mqtt.client-id:station-meteo-backend}") String clientIdPrefix,
            @Value("${mqtt.topic:meteo/capteur/+/data}") String topic,
            @Value("${mqtt.qos:1}") int qos) {
        String clientId = clientIdPrefix + "-" + UUID.randomUUID().toString().substring(0, 6);
        MqttPahoMessageDrivenChannelAdapter adapter =
                new MqttPahoMessageDrivenChannelAdapter(clientId, mqttClientFactory, topic);
        adapter.setCompletionTimeout(5000);
        adapter.setConverter(new DefaultPahoMessageConverter());
        adapter.setQos(qos);
        adapter.setOutputChannel(mqttInputChannel());
        log.info("[MQTT] Adaptateur entrant initialise (clientId={}, topic={}, QoS={})", clientId, topic, qos);
        return adapter;
    }

    @EventListener
    public void onMqttSubscribed(MqttSubscribedEvent event) {
        log.info("[MQTT] Connexion au broker reussie et abonnement actif : {}", event.getMessage());
        mqttService.setConnected(true, "Connecté au broker " + mqttService.getBrokerUrl());
    }

    @EventListener
    public void onMqttConnectionFailed(MqttConnectionFailedEvent event) {
        String causeMsg = event.getCause() != null ? event.getCause().getMessage() : "Connexion impossible";
        log.error("[MQTT] Echec de connexion au broker : {}", causeMsg);
        mqttService.setConnected(false, "Déconnecté (" + causeMsg + ")");
    }
}
