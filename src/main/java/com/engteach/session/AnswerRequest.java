package com.engteach.session;

import com.engteach.profile.PracticeMode;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnswerRequest(
        @NotBlank @Size(min = 20, max = 5000) String text,
        PracticeMode practiceMode,
        @Min(1) @Max(60000) Integer durationMillis) {

    public AnswerRequest {
        text = text == null ? null : text.strip();
    }

    @AssertTrue(message = "Choose typing or voice. A duration is only valid for a voice answer.")
    public boolean isModeValid() {
        return practiceMode != PracticeMode.BOTH && (durationMillis == null || practiceMode == PracticeMode.VOICE);
    }
}
