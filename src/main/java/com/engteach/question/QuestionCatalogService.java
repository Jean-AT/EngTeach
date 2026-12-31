package com.engteach.question;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public final class QuestionCatalogService {

    private final QuestionRepository repository;

    public QuestionCatalogService(QuestionRepository repository) {
        this.repository = repository;
    }

    public List<InterviewQuestion> findQuestions(QuestionFilter filter) {
        return repository.findActive(filter);
    }
}
