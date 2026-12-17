CREATE TABLE practice_sessions (
    session_id VARCHAR(64) PRIMARY KEY,
    learner_id VARCHAR(128) NOT NULL REFERENCES learners (learner_id),
    question_id VARCHAR(64) NOT NULL REFERENCES interview_questions (question_id),
    practice_mode VARCHAR(16) NOT NULL,
    status VARCHAR(16) NOT NULL,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    started_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP WITH TIME ZONE,
    abandoned_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT practice_sessions_mode_check CHECK (practice_mode IN ('TYPED', 'VOICE', 'BOTH')),
    CONSTRAINT practice_sessions_status_check CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'ABANDONED')),
    CONSTRAINT practice_sessions_attempts_check CHECK (attempt_count >= 0)
);

CREATE INDEX practice_sessions_learner_idx ON practice_sessions (learner_id, started_at);
