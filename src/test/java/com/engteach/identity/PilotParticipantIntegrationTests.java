package com.engteach.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@Tag("integration")
@ActiveProfiles("pilot")
@SpringBootTest(properties = "ENGTEACH_IDENTITY_SECRET=pilot-test-secret")
@AutoConfigureMockMvc
class PilotParticipantIntegrationTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private LearnerTokenService tokens;

    @Test
    void pilotCreatesFreshIdentitiesAndNeverAcceptsCallerSuppliedIds() throws Exception {
        mvc.perform(get("/api/v1/system/status"))
                .andExpect(jsonPath("$.pilotEnabled").value(true));
        mvc.perform(post("/api/v1/audio/validate")).andExpect(status().isUnauthorized());
        String first = participant();
        String second = participant();
        assertThat(tokens.resolveLearnerId(first).orElseThrow())
                .startsWith("pilot-")
                .isNotEqualTo("pilot-existing")
                .isNotEqualTo(tokens.resolveLearnerId(second).orElseThrow());
        mvc.perform(get("/api/v1/learner/me").header("Authorization", "Bearer " + first))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/sessions/history")).andExpect(status().isUnauthorized());
    }

    private String participant() throws Exception {
        var response = mvc.perform(post("/api/v1/pilot/participants")
                        .param("learnerId", "pilot-existing")
                        .contentType("application/json")
                        .content("{\"learnerId\":\"pilot-existing\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn()
                .getResponse();
        return mapper.readTree(response.getContentAsString()).get("token").asText();
    }
}
