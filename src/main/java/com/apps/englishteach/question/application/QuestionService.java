package com.apps.englishteach.question.application;

import com.apps.englishteach.question.domain.InterviewCategory;
import com.apps.englishteach.question.domain.Question;
import com.apps.englishteach.question.domain.QuestionDifficulty;
import com.apps.englishteach.question.domain.QuestionId;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

public final class QuestionService {

    private final QuestionRepository repository;
    private final Clock clock;

    public QuestionService(QuestionRepository repository, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public Question createDraft(
            String prompt,
            InterviewCategory category,
            QuestionDifficulty difficulty,
            List<String> expectedCompetencies) {
        Question question = Question.draft(
                QuestionId.newId(), prompt, category, difficulty, expectedCompetencies, clock.instant());
        return repository.save(question);
    }

    public Question publish(QuestionId id) {
        return save(load(id).publish(clock.instant()));
    }

    public Question archive(QuestionId id) {
        return save(load(id).archive(clock.instant()));
    }

    public Question find(QuestionId id) {
        return load(id);
    }

    private Question load(QuestionId id) {
        Objects.requireNonNull(id, "id must not be null");
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Question not found: " + id.value()));
    }

    private Question save(Question question) {
        return repository.save(question);
    }
}
