package com.stationmeteo.mqtt;

import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

/**
 * Abonne Spring Integration consommant les messages depuis le canal 'mqttInputChannel'.
 */
@Component
public class MqttSubscriber {

    private final MqttMessageHandler messageHandler;

    public MqttSubscriber(MqttMessageHandler messageHandler) {
        this.messageHandler = messageHandler;
    }

    @ServiceActivator(inputChannel = "mqttInputChannel")
    public void onMessage(Message<String> message) {
        String topic = message.getHeaders().get(MqttHeaders.RECEIVED_TOPIC, String.class);
        Boolean duplicate = message.getHeaders().get(MqttHeaders.DUPLICATE, Boolean.class);
        messageHandler.handleRawMessage(topic, message.getPayload(), Boolean.TRUE.equals(duplicate));
    }
}
