package com.engteach.question;

import java.util.List;
import java.util.Optional;

public interface QuestionRepository {

    List<InterviewQuestion> findActive(QuestionFilter filter);

    Optional<InterviewQuestion> findActiveById(String questionId);
}
