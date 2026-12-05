package com.stationmeteo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entree principal de l'application StationMeteo-Backend.
 */
@SpringBootApplication
public class StationMeteoApplication {

    public static void main(String[] args) {
        SpringApplication.run(StationMeteoApplication.class, args);
    }
}
