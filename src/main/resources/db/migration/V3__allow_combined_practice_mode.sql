ALTER TABLE learner_profiles DROP CONSTRAINT learner_profiles_practice_mode_check;
ALTER TABLE learner_profiles
    ADD CONSTRAINT learner_profiles_practice_mode_check CHECK (preferred_practice_mode IN ('TYPED', 'VOICE', 'BOTH'));

ALTER TABLE interview_questions DROP CONSTRAINT interview_questions_practice_mode_check;
ALTER TABLE interview_questions
    ADD CONSTRAINT interview_questions_practice_mode_check CHECK (practice_mode IN ('TYPED', 'VOICE', 'BOTH'));
