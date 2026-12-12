package com.apps.englishteach.evaluation.application;

import com.apps.englishteach.evaluation.domain.Evaluation;
import com.apps.englishteach.evaluation.domain.EvaluationId;

import java.util.Optional;

public interface EvaluationRepository {

    Optional<Evaluation> findById(EvaluationId id);

    Evaluation save(Evaluation evaluation);
}
