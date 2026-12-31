package com.engteach;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
            "NVIDIA_API_KEY=test-nvidia-api-key",
            "NVIDIA_MODEL=test-nvidia-model",
            "DATABASE_URL=jdbc:postgresql://localhost:5432/engteach",
            "DATABASE_USERNAME=test-database-username",
            "DATABASE_PASSWORD=test-database-password",
            "ENGTEACH_IDENTITY_SECRET=test-identity-secret"
        })
@AutoConfigureMockMvc
class EngTeachApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void statusReportsConfiguredServicesWithoutReturningCredentials() throws Exception {
        mockMvc.perform(get("/api/v1/system/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application").value("engteach"))
                .andExpect(jsonPath("$.nvidiaConfigured").value(true))
                .andExpect(jsonPath("$.pilotEnabled").value(false))
                .andExpect(jsonPath("$.databaseConfigured").value(true))
                .andExpect(jsonPath("$.nvidiaModel").value("test-nvidia-model"))
                .andExpect(content().string(not(containsString("test-nvidia-api-key"))))
                .andExpect(content().string(not(containsString("test-database-username"))))
                .andExpect(content().string(not(containsString("test-database-password"))));
    }
}
