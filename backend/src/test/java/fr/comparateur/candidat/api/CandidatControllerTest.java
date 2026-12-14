package fr.comparateur.candidat.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import fr.comparateur.candidat.domaine.Candidat;
import fr.comparateur.candidat.service.CandidatService;

@WebMvcTest(CandidatController.class)
class CandidatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CandidatService service;

    @Test
    void listeLesCandidats() throws Exception {
        when(service.findAll()).thenReturn(List.of(new Candidat("candidat-a", "Candidat A", "Parti fictif 1", true)));

        mockMvc.perform(get("/api/candidats"))
                .andExpect(status().isOk())
                // Windows PowerShell 5.1 a besoin du charset pour afficher les accents correctement
                .andExpect(header().string("Content-Type", containsString("charset=UTF-8")))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("candidat-a"));
    }

    @Test
    void renvoie404SiCandidatInconnu() throws Exception {
        when(service.findById("inconnu")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/candidats/inconnu"))
                .andExpect(status().isNotFound());
    }
}
