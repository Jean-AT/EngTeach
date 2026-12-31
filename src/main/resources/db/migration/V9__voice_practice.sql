ALTER TABLE practice_attempts
    ADD COLUMN duration_millis INTEGER CHECK (duration_millis BETWEEN 1 AND 60000);

-- These interview prompts accept either a written answer or an approved transcript.
UPDATE interview_questions SET practice_mode = 'BOTH'
WHERE practice_mode = 'TYPED' AND question_id IN (
    'q-java-solid',
    'q-spring-transactions',
    'q-react-state',
    'q-introduction',
    'q-project-explanation',
    'q-team-conflict',
    'q-feedback',
    'q-priorities',
    'q-java-collections',
    'q-java-exceptions',
    'q-spring-dependency-injection',
    'q-spring-web-validation',
    'q-spring-transactions-alt',
    'q-api-versioning',
    'q-api-idempotency',
    'q-api-pagination',
    'q-api-errors',
    'q-database-index',
    'q-database-transactions',
    'q-database-migration',
    'q-database-normalization',
    'q-testing-unit-integration',
    'q-testing-flaky',
    'q-testing-contract',
    'q-debugging-production',
    'q-debugging-memory',
    'q-debugging-frontend',
    'q-architecture-boundaries',
    'q-architecture-caching',
    'q-architecture-events',
    'q-situational-unknown',
    'q-situational-deadline',
    'q-situational-ownership',
    'q-situational-mentoring'
);
