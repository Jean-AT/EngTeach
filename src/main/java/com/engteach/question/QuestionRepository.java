package com.engteach.question;

import java.util.List;

public interface QuestionRepository {

    List<InterviewQuestion> findActive(QuestionFilter filter);
}
