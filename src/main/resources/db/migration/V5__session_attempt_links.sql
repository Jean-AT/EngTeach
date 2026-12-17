ALTER TABLE practice_sessions ADD COLUMN parent_session_id VARCHAR(64) REFERENCES practice_sessions (session_id);
ALTER TABLE practice_sessions ADD COLUMN attempt_number INTEGER NOT NULL DEFAULT 1;
ALTER TABLE practice_sessions ADD CONSTRAINT practice_sessions_attempt_number_check CHECK (attempt_number > 0);

CREATE INDEX practice_sessions_parent_idx ON practice_sessions (parent_session_id, attempt_number);
