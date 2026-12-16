package com.engteach.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag("integration")
@ActiveProfiles("dev")
@SpringBootTest(properties = "ENGTEACH_IDENTITY_SECRET=test-identity-secret")
@AutoConfigureMockMvc
@Import(ApiExceptionHandlerIntegrationTests.TestApiController.class)
class ApiExceptionHandlerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void validationErrorsContainFieldLevelDetails() throws Exception {
        mockMvc.perform(post("/api/v1/test/validation")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.violations[0].field").value("name"))
                .andExpect(jsonPath("$.violations[0].code").value("FIELD_INVALID"));
    }

    @Test
    void missingResourcesAndConflictsUseStableCodes() throws Exception {
        mockMvc.perform(get("/api/v1/test/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOMAIN_CONFLICT"));
    }

    @Test
    void unexpectedErrorsDoNotExposeInternalDetails() throws Exception {
        mockMvc.perform(get("/api/v1/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("secret"))));
    }

    @RestController
    @RequestMapping("/api/v1/test")
    static final class TestApiController {

        @PostMapping("/validation")
        void validation(@Valid @RequestBody TestRequest request) {}

        @GetMapping("/missing")
        void missing() {
            throw new ResourceNotFoundException("Question was not found");
        }

        @GetMapping("/conflict")
        void conflict() {
            throw new DomainConflictException("Question already exists");
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException("database password=secret");
        }
    }

    record TestRequest(@NotBlank String name) {}
}
