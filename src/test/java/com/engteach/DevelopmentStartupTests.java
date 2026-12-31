package com.engteach;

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
@SpringBootTest(
        properties = {
            "NVIDIA_API_KEY=",
            "DATABASE_URL=",
            "DATABASE_USERNAME=",
            "DATABASE_PASSWORD=",
            "ENGTEACH_IDENTITY_SECRET=test-identity-secret"
        })
@AutoConfigureMockMvc
class DevelopmentStartupTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void developmentStartsWithoutCredentialsAndReportsThemAsUnconfigured() throws Exception {
        mockMvc.perform(get("/api/v1/system/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nvidiaConfigured").value(false))
                .andExpect(jsonPath("$.databaseConfigured").value(false));
    }
}
