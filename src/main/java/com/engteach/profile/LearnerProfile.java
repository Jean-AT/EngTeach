package com.engteach.profile;

import java.util.List;

public record LearnerProfile(
        String learnerId,
        CareerRole careerRole,
        Seniority seniority,
        List<String> technologies,
        EnglishLevel englishLevel,
        String goals,
        PracticeMode preferredPracticeMode) {}
