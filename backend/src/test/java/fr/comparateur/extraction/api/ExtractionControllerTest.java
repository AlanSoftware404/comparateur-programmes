package fr.comparateur.extraction.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import fr.comparateur.extraction.service.ExtractionService;
import fr.comparateur.llm.domaine.ModeleInconnuException;

/** Vérifie que les erreurs métier passent par le gestionnaire global et deviennent des 400 lisibles. */
@WebMvcTest(ExtractionController.class)
class ExtractionControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ExtractionService service;

    @Test
    void unModeleInconnuDonneUne400AvecUnMessage() throws Exception {
        when(service.extraire(any(), any())).thenThrow(new ModeleInconnuException("gpt-99", List.of("haiku")));

        mockMvc.perform(post("/api/extraction")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texte\":\"Un texte\",\"modele\":\"gpt-99\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value("Modèle inconnu : gpt-99. Disponibles : [haiku]"));
    }
}
