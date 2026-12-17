package com.engteach.question;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@Tag("integration")
@ActiveProfiles("dev")
@SpringBootTest(properties = "ENGTEACH_IDENTITY_SECRET=test-identity-secret")
@AutoConfigureMockMvc
class QuestionCatalogIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void seedCatalogIsAvailableAndSupportsLearnerProfileFilters() throws Exception {
        mockMvc.perform(get("/api/v1/questions")
                        .param("role", "BACKEND_ENGINEER")
                        .param("seniority", "MID")
                        .param("technology", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value("q-java-solid"))
                .andExpect(jsonPath("$.items[0].expectedCompetencies.length()").value(3));
    }

    @Test
    void inactiveQuestionsAreNeverOfferedAndEmptyFiltersAreSuccessful() throws Exception {
        mockMvc.perform(get("/api/v1/questions").param("role", "DATA_ENGINEER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());

        mockMvc.perform(get("/api/v1/questions").param("practiceMode", "TYPED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isNotEmpty());
    }
}
