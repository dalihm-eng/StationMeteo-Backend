package com.stationmeteo.service;

import com.stationmeteo.dto.MqttMeasurementDTO;
import com.stationmeteo.entity.Capteur;
import com.stationmeteo.entity.Emplacement;
import com.stationmeteo.entity.Mesure;
import com.stationmeteo.repository.CapteurRepository;
import com.stationmeteo.repository.EmplacementRepository;
import com.stationmeteo.repository.MesureRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Tests de persistance JPA, requetes personnalisees et filtrage d'historique (Etape 4).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MesurePersistenceAndFilterTest {

    @Autowired
    private MesureService mesureService;

    @Autowired
    private MesureRepository mesureRepository;

    @Autowired
    private CapteurRepository capteurRepository;

    @Autowired
    private EmplacementRepository emplacementRepository;

    @Autowired
    private MockMvc mockMvc;

    private Capteur c01;
    private Capteur c02;
    private Capteur c03Inactif;

    @BeforeEach
    void setUp() {
        mesureRepository.deleteAll();
        capteurRepository.deleteAll();
        emplacementRepository.deleteAll();

        Emplacement serre = emplacementRepository.save(new Emplacement("Serre A1", "Serre nord"));
        c01 = capteurRepository.save(new Capteur("C01", "Capteur Serre", "Temp/Hum", true, serre));
        c02 = capteurRepository.save(new Capteur("C02", "Capteur Toit", "Temp/Hum", true, serre));
        c03Inactif = capteurRepository.save(new Capteur("C03", "Capteur Hors Service", "Temp/Hum", false, serre));
    }

    @Test
    void shouldPersistValidMeasurementsAndRejectUnknownOrInactiveOrDuplicate() {
        var ok1 = mesureService.enregistrerDepuisMqtt(new MqttMeasurementDTO("C01", 22.5, 65.0), false);
        var unknown = mesureService.enregistrerDepuisMqtt(new MqttMeasurementDTO("C99", 21.0, 55.0), false);
        var inactive = mesureService.enregistrerDepuisMqtt(new MqttMeasurementDTO("C03", 19.0, 60.0), false);
        var duplicateFlag = mesureService.enregistrerDepuisMqtt(new MqttMeasurementDTO("C01", 22.5, 65.0), true);

        assertThat(ok1.persisted()).isTrue();
        assertThat(unknown.persisted()).isFalse();
        assertThat(inactive.persisted()).isFalse();
        assertThat(duplicateFlag.persisted()).isFalse();
        assertThat(mesureRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldFilterByCapteurAndPeriodAndSortInHistorique() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        mesureRepository.save(new Mesure(now.minusDays(5), 15.0, 80.0, c01));
        mesureRepository.save(new Mesure(now.minusHours(2), 23.4, 62.0, c01));
        mesureRepository.save(new Mesure(now.minusMinutes(10), 19.8, 70.0, c02));

        // Requetes personnalisees repository
        assertThat(mesureRepository.findByCapteurIdOrderByHorodatageDesc("C01", PageRequest.of(0, 10)).getTotalElements())
                .isEqualTo(2);
        assertThat(mesureRepository.findByHorodatageBetweenOrderByHorodatageDesc(
                now.minusHours(24), now.plusMinutes(1), PageRequest.of(0, 10)).getTotalElements())
                .isEqualTo(2);
        assertThat(mesureRepository.findTop20ByOrderByHorodatageDesc()).hasSize(3);

        // Filtre web par capteur C01
        mockMvc.perform(get("/mesures").param("capteurId", "C01"))
                .andExpect(status().isOk())
                .andExpect(view().name("mesures/historique"))
                .andExpect(content().string(containsString("23.4 °C")))
                .andExpect(content().string(not(containsString("19.8 °C"))));

        // Filtre web par periode 24h
        mockMvc.perform(get("/mesures").param("periode", "24h"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("23.4 °C")))
                .andExpect(content().string(containsString("19.8 °C")))
                .andExpect(content().string(not(containsString("15.0 °C"))));
    }
}
