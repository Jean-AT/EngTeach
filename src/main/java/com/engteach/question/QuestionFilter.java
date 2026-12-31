package com.engteach.question;

import com.engteach.profile.CareerRole;
import com.engteach.profile.PracticeMode;
import com.engteach.profile.Seniority;

public record QuestionFilter(
        QuestionCategory category,
        CareerRole role,
        Seniority seniority,
        String technology,
        QuestionDifficulty difficulty,
        PracticeMode practiceMode) {}
