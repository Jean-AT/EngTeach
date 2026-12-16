package com.engteach.profile;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public final class InMemoryLearnerProfileRepository implements LearnerProfileRepository {

    private final Map<String, LearnerProfile> profiles = new ConcurrentHashMap<>();

    @Override
    public Optional<LearnerProfile> findByLearnerId(String learnerId) {
        return Optional.ofNullable(profiles.get(learnerId));
    }

    @Override
    public LearnerProfile save(LearnerProfile profile) {
        profiles.put(profile.learnerId(), profile);
        return profile;
    }
}
