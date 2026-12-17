ALTER TABLE practice_attempts
    ADD COLUMN rubric_version VARCHAR(64) NOT NULL DEFAULT 'evaluation-result-v1';

ALTER TABLE practice_attempts
    ADD COLUMN evaluation_result_json TEXT;
