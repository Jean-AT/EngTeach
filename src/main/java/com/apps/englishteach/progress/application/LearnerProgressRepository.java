package com.apps.englishteach.progress.application;

import com.apps.englishteach.learner.domain.LearnerId;
import com.apps.englishteach.progress.domain.LearnerProgress;

import java.util.Optional;

public interface LearnerProgressRepository {

    Optional<LearnerProgress> findByLearnerId(LearnerId learnerId);

    LearnerProgress save(LearnerProgress progress);
}
