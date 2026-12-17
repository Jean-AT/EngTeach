CREATE TABLE interview_questions (
    question_id VARCHAR(64) PRIMARY KEY,
    prompt VARCHAR(1000) NOT NULL,
    category VARCHAR(32) NOT NULL,
    career_role VARCHAR(32) NOT NULL,
    seniority VARCHAR(16) NOT NULL,
    technology VARCHAR(80) NOT NULL,
    difficulty VARCHAR(16) NOT NULL,
    expected_competencies TEXT NOT NULL,
    practice_mode VARCHAR(16) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT interview_questions_category_check CHECK (category IN ('BEHAVIORAL', 'DESIGN', 'TECHNICAL')),
    CONSTRAINT interview_questions_role_check CHECK (career_role IN (
        'BACKEND_ENGINEER', 'FRONTEND_ENGINEER', 'FULLSTACK_ENGINEER', 'DATA_ENGINEER',
        'DEVOPS_ENGINEER', 'QA_ENGINEER', 'PRODUCT_MANAGER', 'OTHER'
    )),
    CONSTRAINT interview_questions_seniority_check CHECK (seniority IN ('STUDENT', 'JUNIOR', 'MID', 'SENIOR', 'LEAD')),
    CONSTRAINT interview_questions_difficulty_check CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    CONSTRAINT interview_questions_practice_mode_check CHECK (practice_mode IN ('TYPED', 'VOICE'))
);

CREATE INDEX interview_questions_filter_idx
    ON interview_questions (active, career_role, seniority, technology, difficulty, practice_mode);

INSERT INTO interview_questions (
    question_id, prompt, category, career_role, seniority, technology, difficulty,
    expected_competencies, practice_mode, active
)
SELECT 'q-java-solid', 'Explain dependency inversion and give a Java example.', 'DESIGN',
       'BACKEND_ENGINEER', 'MID', 'Java', 'MEDIUM',
       'Explain abstractions;Separate policy from implementation;Mention testability', 'TYPED', TRUE
WHERE NOT EXISTS (SELECT 1 FROM interview_questions WHERE question_id = 'q-java-solid');

INSERT INTO interview_questions (
    question_id, prompt, category, career_role, seniority, technology, difficulty,
    expected_competencies, practice_mode, active
)
SELECT 'q-spring-transactions', 'How would you make a Spring service operation transactional?', 'TECHNICAL',
       'BACKEND_ENGINEER', 'SENIOR', 'Spring', 'HARD',
       'Define transaction boundary;Discuss rollback;Identify consistency trade-offs', 'TYPED', TRUE
WHERE NOT EXISTS (SELECT 1 FROM interview_questions WHERE question_id = 'q-spring-transactions');

INSERT INTO interview_questions (
    question_id, prompt, category, career_role, seniority, technology, difficulty,
    expected_competencies, practice_mode, active
)
SELECT 'q-react-state', 'How do you choose state ownership in a React application?', 'DESIGN',
       'FRONTEND_ENGINEER', 'JUNIOR', 'React', 'EASY',
       'Separate local and shared state;Explain data flow;Mention maintainability', 'TYPED', TRUE
WHERE NOT EXISTS (SELECT 1 FROM interview_questions WHERE question_id = 'q-react-state');
