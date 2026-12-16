package com.engteach.identity;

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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@Tag("integration")
@ActiveProfiles("dev")
@SpringBootTest(properties = "ENGTEACH_IDENTITY_SECRET=test-identity-secret")
@AutoConfigureMockMvc
class LearnerIdentityIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LearnerTokenService tokenService;

    @Test
    void protectedEndpointRejectsMissingTokenConsistently() throws Exception {
        mockMvc.perform(get("/api/v1/learner/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("Authentication is required"));
    }

    @Test
    void protectedEndpointResolvesLearnerFromValidSignedToken() throws Exception {
        String token = tokenService.issueToken("learner-42");

        mockMvc.perform(withBearer(get("/api/v1/learner/me"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.learnerId").value("learner-42"));
    }

    @Test
    void protectedEndpointRejectsTamperedToken() throws Exception {
        String token = tokenService.issueToken("learner-42") + "tampered";

        mockMvc.perform(withBearer(get("/api/v1/learner/me"), token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    private static MockHttpServletRequestBuilder withBearer(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }
}
