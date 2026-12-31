package com.engteach.session;

import com.engteach.profile.PracticeMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PracticeSessionRequest(@NotBlank String questionId, @NotNull PracticeMode practiceMode) {}
