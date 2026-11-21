package fr.comparateur.candidat.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import fr.comparateur.candidat.service.CandidatService;

@WebMvcTest(CandidatController.class)
@Import(CandidatService.class)
class CandidatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listeLesCandidats() throws Exception {
        mockMvc.perform(get("/api/candidats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value("candidat-a"));
    }

    @Test
    void renvoie404SiCandidatInconnu() throws Exception {
        mockMvc.perform(get("/api/candidats/inconnu"))
                .andExpect(status().isNotFound());
    }
}
