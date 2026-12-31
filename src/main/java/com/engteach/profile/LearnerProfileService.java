package com.engteach.profile;

import com.engteach.api.DomainConflictException;
import com.engteach.api.ResourceNotFoundException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public final class LearnerProfileService {

    private final LearnerProfileRepository repository;

    public LearnerProfileService(LearnerProfileRepository repository) {
        this.repository = repository;
    }

    public LearnerProfile get(String learnerId) {
        return repository
                .findByLearnerId(learnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Learner profile was not found"));
    }

    public LearnerProfile create(String learnerId, LearnerProfileRequest request) {
        LearnerProfile profile = request.toProfile(learnerId);
        try {
            repository.create(profile);
        } catch (DuplicateKeyException duplicate) {
            throw new DomainConflictException("Learner profile already exists");
        }
        return profile;
    }

    public LearnerProfile update(String learnerId, LearnerProfileRequest request) {
        LearnerProfile profile = request.toProfile(learnerId);
        if (!repository.update(profile)) {
            throw new ResourceNotFoundException("Learner profile was not found");
        }
        return profile;
    }
}
