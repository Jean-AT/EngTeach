ALTER TABLE practice_sessions DROP CONSTRAINT practice_sessions_status_check;
ALTER TABLE practice_sessions
    ADD CONSTRAINT practice_sessions_status_check CHECK (status IN ('IN_PROGRESS', 'SUBMITTED', 'COMPLETED', 'ABANDONED'));

CREATE TABLE practice_attempts (
    attempt_id VARCHAR(64) PRIMARY KEY,
    session_id VARCHAR(64) NOT NULL UNIQUE REFERENCES practice_sessions (session_id),
    learner_id VARCHAR(128) NOT NULL REFERENCES learners (learner_id),
    answer_text VARCHAR(5000) NOT NULL,
    evaluation_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    submitted_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT practice_attempts_evaluation_status_check CHECK (evaluation_status IN ('PENDING', 'COMPLETED', 'FAILED'))
);

CREATE INDEX practice_attempts_learner_idx ON practice_attempts (learner_id, submitted_at);
