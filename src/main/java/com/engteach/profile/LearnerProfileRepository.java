package com.engteach.profile;

import java.util.Optional;

public interface LearnerProfileRepository {

    Optional<LearnerProfile> findByLearnerId(String learnerId);

    LearnerProfile save(LearnerProfile profile);
}
