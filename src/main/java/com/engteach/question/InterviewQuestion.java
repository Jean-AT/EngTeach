package com.engteach.question;

import com.engteach.profile.CareerRole;
import com.engteach.profile.PracticeMode;
import com.engteach.profile.Seniority;
import java.util.List;

public record InterviewQuestion(
        String id,
        String prompt,
        QuestionCategory category,
        CareerRole role,
        Seniority seniority,
        String technology,
        QuestionDifficulty difficulty,
        List<String> expectedCompetencies,
        PracticeMode practiceMode,
        String answerGuidance) {}
