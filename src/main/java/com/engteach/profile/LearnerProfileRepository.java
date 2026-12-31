package com.engteach.profile;

import java.util.Optional;

public interface LearnerProfileRepository {

    Optional<LearnerProfile> findByLearnerId(String learnerId);

    void create(LearnerProfile profile);

    boolean update(LearnerProfile profile);
}
