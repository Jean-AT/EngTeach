package com.apps.englishteach.question.application;

import com.apps.englishteach.question.domain.Question;
import com.apps.englishteach.question.domain.QuestionId;

import java.util.Optional;

public interface QuestionRepository {

    Optional<Question> findById(QuestionId id);

    Question save(Question question);
}
