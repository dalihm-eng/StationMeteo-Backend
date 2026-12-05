package com.stationmeteo.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * Configuration WebSocket / STOMP pour la diffusion temps reel des mesures (Etape 5).
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private static final Logger log = LoggerFactory.getLogger(WebSocketConfig.class);

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
        log.info("[WebSocket] Broker STOMP simple active sur /topic");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws-meteo")
                .setAllowedOriginPatterns("*")
                .withSockJS();
        registry.addEndpoint("/ws-meteo-raw")
                .setAllowedOriginPatterns("*");
        log.info("[WebSocket] Endpoints STOMP enregistres : /ws-meteo (SockJS) et /ws-meteo-raw");
    }
}
