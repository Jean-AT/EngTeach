package com.engteach.session;

import com.engteach.profile.PracticeMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public final class JdbcPracticeSessionRepository implements PracticeSessionRepository {

    private static final String SELECT_COLUMNS =
            """
            SELECT session_id, learner_id, question_id, practice_mode, status, attempt_count,
                   attempt_number, parent_session_id, started_at, completed_at, abandoned_at
            FROM practice_sessions
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcPracticeSessionRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public PracticeSession create(String learnerId, String questionId, PracticeMode practiceMode) {
        String sessionId = UUID.randomUUID().toString();
        jdbcTemplate.update(
                "INSERT INTO learners (learner_id) SELECT :learnerId WHERE NOT EXISTS "
                        + "(SELECT 1 FROM learners WHERE learner_id = :learnerId)",
                new MapSqlParameterSource("learnerId", learnerId));
        jdbcTemplate.update(
                "INSERT INTO practice_sessions (session_id, learner_id, question_id, practice_mode, status) "
                        + "VALUES (:sessionId, :learnerId, :questionId, :practiceMode, :status)",
                new MapSqlParameterSource()
                        .addValue("sessionId", sessionId)
                        .addValue("learnerId", learnerId)
                        .addValue("questionId", questionId)
                        .addValue("practiceMode", practiceMode.name())
                        .addValue("status", SessionStatus.IN_PROGRESS.name()));
        return findByIdAndLearner(sessionId, learnerId).orElseThrow();
    }

    @Override
    public Optional<PracticeSession> findByIdAndLearner(String sessionId, String learnerId) {
        return jdbcTemplate
                .query(
                        SELECT_COLUMNS + "WHERE session_id = :sessionId AND learner_id = :learnerId",
                        new MapSqlParameterSource()
                                .addValue("sessionId", sessionId)
                                .addValue("learnerId", learnerId),
                        (resultSet, rowNumber) -> map(resultSet))
                .stream()
                .findFirst();
    }

    @Override
    public PracticeSession createRetry(String learnerId, PracticeSession original) {
        String sessionId = UUID.randomUUID().toString();
        jdbcTemplate.update(
                "INSERT INTO practice_sessions (session_id, learner_id, question_id, practice_mode, status, "
                        + "attempt_number, parent_session_id) VALUES (:sessionId, :learnerId, :questionId, "
                        + ":practiceMode, :status, :attemptNumber, :parentSessionId)",
                new MapSqlParameterSource()
                        .addValue("sessionId", sessionId)
                        .addValue("learnerId", learnerId)
                        .addValue("questionId", original.questionId())
                        .addValue("practiceMode", original.practiceMode().name())
                        .addValue("status", SessionStatus.IN_PROGRESS.name())
                        .addValue("attemptNumber", original.attemptNumber() + 1)
                        .addValue("parentSessionId", original.sessionId()));
        return findByIdAndLearner(sessionId, learnerId).orElseThrow();
    }

    @Override
    public PracticeSession transition(
            String sessionId, String learnerId, SessionStatus expected, SessionStatus target) {
        String timestampColumn = target == SessionStatus.COMPLETED ? "completed_at" : "abandoned_at";
        int updated = jdbcTemplate.update(
                "UPDATE practice_sessions SET status = :target, " + timestampColumn + " = CURRENT_TIMESTAMP "
                        + "WHERE session_id = :sessionId AND learner_id = :learnerId AND status = :expected",
                new MapSqlParameterSource()
                        .addValue("target", target.name())
                        .addValue("sessionId", sessionId)
                        .addValue("learnerId", learnerId)
                        .addValue("expected", expected.name()));
        if (updated == 0) {
            throw new IllegalStateException("Practice session is not in a transitionable state");
        }
        return findByIdAndLearner(sessionId, learnerId).orElseThrow();
    }

    private static PracticeSession map(ResultSet resultSet) throws SQLException {
        return new PracticeSession(
                resultSet.getString("session_id"),
                resultSet.getString("learner_id"),
                resultSet.getString("question_id"),
                PracticeMode.valueOf(resultSet.getString("practice_mode")),
                SessionStatus.valueOf(resultSet.getString("status")),
                resultSet.getInt("attempt_count"),
                resultSet.getInt("attempt_number"),
                resultSet.getString("parent_session_id"),
                resultSet.getObject("started_at", OffsetDateTime.class),
                resultSet.getObject("completed_at", OffsetDateTime.class),
                resultSet.getObject("abandoned_at", OffsetDateTime.class));
    }
}
