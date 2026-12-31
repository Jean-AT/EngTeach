package com.engteach.profile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record LearnerProfileRequest(
        @NotNull CareerRole careerRole,
        @NotNull Seniority seniority,
        @NotEmpty @Size(max = 20) List<@NotBlank @Size(max = 80) String> technologies,
        @NotNull EnglishLevel englishLevel,
        @NotBlank @Size(max = 1000) String goals,
        @NotNull PracticeMode preferredPracticeMode) {

    LearnerProfile toProfile(String learnerId) {
        return new LearnerProfile(
                learnerId,
                careerRole,
                seniority,
                List.copyOf(technologies),
                englishLevel,
                goals,
                preferredPracticeMode);
    }
}
