CREATE TABLE learners (
    learner_id VARCHAR(128) PRIMARY KEY,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE learner_profiles (
    learner_id VARCHAR(128) PRIMARY KEY REFERENCES learners (learner_id),
    career_role VARCHAR(32) NOT NULL,
    seniority VARCHAR(16) NOT NULL,
    technologies TEXT NOT NULL,
    english_level VARCHAR(2) NOT NULL,
    goals VARCHAR(1000) NOT NULL,
    preferred_practice_mode VARCHAR(16) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT learner_profiles_career_role_check CHECK (career_role IN (
        'BACKEND_ENGINEER', 'FRONTEND_ENGINEER', 'FULLSTACK_ENGINEER', 'DATA_ENGINEER',
        'DEVOPS_ENGINEER', 'QA_ENGINEER', 'PRODUCT_MANAGER', 'OTHER'
    )),
    CONSTRAINT learner_profiles_seniority_check CHECK (seniority IN ('STUDENT', 'JUNIOR', 'MID', 'SENIOR', 'LEAD')),
    CONSTRAINT learner_profiles_english_level_check CHECK (english_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    CONSTRAINT learner_profiles_practice_mode_check CHECK (preferred_practice_mode IN ('TYPED', 'VOICE'))
);

CREATE INDEX learner_profiles_updated_at_idx ON learner_profiles (updated_at);
