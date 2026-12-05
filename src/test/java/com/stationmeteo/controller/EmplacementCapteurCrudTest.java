package com.stationmeteo.controller;

import com.stationmeteo.entity.Emplacement;
import com.stationmeteo.repository.CapteurRepository;
import com.stationmeteo.repository.EmplacementRepository;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Tests complets CRUD et validation Jakarta pour Emplacement et Capteur (Etape 2).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmplacementCapteurCrudTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CapteurRepository capteurRepository;

    @Autowired
    private EmplacementRepository emplacementRepository;

    @BeforeEach
    void cleanDatabase() {
        capteurRepository.deleteAll();
        emplacementRepository.deleteAll();
    }

    @Test
    void crudEmplacementEtCapteurCompletAvecValidation() throws Exception {
        // 1. Validation emplacement vide
        mockMvc.perform(post("/emplacements/enregistrer")
                        .param("nom", "")
                        .param("description", "Zone test"))
                .andExpect(status().isOk())
                .andExpect(view().name("emplacements/formulaire"))
                .andExpect(model().attributeHasFieldErrors("emplacement", "nom"));

        // 2. Creation emplacement valide
        mockMvc.perform(post("/emplacements/enregistrer")
                        .param("nom", "Serre A1")
                        .param("description", "Serre experimentale"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/emplacements"));

        Emplacement serre = emplacementRepository.findAll().get(0);
        assertThat(serre.getNom()).isEqualTo("Serre A1");

        // 3. Validation capteur invalide (champs obligatoires manquants)
        mockMvc.perform(post("/capteurs/enregistrer")
                        .param("id", "")
                        .param("nom", "")
                        .param("type", "")
                        .param("emplacement", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("capteurs/formulaire"))
                .andExpect(model().attributeHasFieldErrors("capteur", "id", "nom", "type", "emplacement"));

        // 4. Creation capteur C01 valide
        mockMvc.perform(post("/capteurs/enregistrer")
                        .param("id", "C01")
                        .param("nom", "Capteur Serre")
                        .param("type", "Temp/Hum")
                        .param("actif", "true")
                        .param("emplacement", serre.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/capteurs"));

        // 5. Unicite de l'identifiant C01
        mockMvc.perform(post("/capteurs/enregistrer")
                        .param("id", "C01")
                        .param("nom", "Doublon")
                        .param("type", "Temp/Hum")
                        .param("actif", "true")
                        .param("emplacement", serre.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("capteurs/formulaire"))
                .andExpect(model().attributeHasFieldErrors("capteur", "id"));

        // 6. Liste et consultation du capteur C01
        mockMvc.perform(get("/capteurs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("C01")))
                .andExpect(content().string(containsString("Serre A1")));

        mockMvc.perform(get("/capteurs/C01"))
                .andExpect(status().isOk())
                .andExpect(view().name("capteurs/detail"))
                .andExpect(content().string(containsString("meteo/capteur/C01/data")));

        // 7. Modification et bascule actif/inactif
        mockMvc.perform(post("/capteurs/modifier/C01")
                        .param("nom", "Capteur Serre Modifie")
                        .param("type", "Température")
                        .param("actif", "true")
                        .param("emplacement", serre.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/capteurs"));

        assertThat(capteurRepository.findById("C01")).get()
                .satisfies(c -> assertThat(c.getNom()).isEqualTo("Capteur Serre Modifie"));

        mockMvc.perform(post("/capteurs/C01/toggle"))
                .andExpect(status().is3xxRedirection());
        assertThat(capteurRepository.findById("C01")).get()
                .satisfies(c -> assertThat(c.isActif()).isFalse());

        // 8. Refus de suppression d'emplacement si capteur rattache
        mockMvc.perform(post("/emplacements/supprimer/" + serre.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));
        assertThat(emplacementRepository.existsById(serre.getId())).isTrue();

        // 9. Suppression capteur puis emplacement
        mockMvc.perform(post("/capteurs/supprimer/C01"))
                .andExpect(status().is3xxRedirection());
        assertThat(capteurRepository.existsById("C01")).isFalse();

        mockMvc.perform(post("/emplacements/supprimer/" + serre.getId()))
                .andExpect(status().is3xxRedirection());
        assertThat(emplacementRepository.existsById(serre.getId())).isFalse();
    }
}
