package com.engteach.profile;

import com.engteach.api.DomainConflictException;
import com.engteach.api.ResourceNotFoundException;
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
        if (repository.findByLearnerId(learnerId).isPresent()) {
            throw new DomainConflictException("Learner profile already exists");
        }
        return repository.save(request.toProfile(learnerId));
    }

    public LearnerProfile update(String learnerId, LearnerProfileRequest request) {
        get(learnerId);
        return repository.save(request.toProfile(learnerId));
    }
}
