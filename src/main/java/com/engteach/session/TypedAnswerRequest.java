package com.engteach.session;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TypedAnswerRequest(@NotBlank @Size(min = 20, max = 5000) String text) {}
