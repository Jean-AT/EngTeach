package com.engteach.session;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public final class JdbcPracticeAttemptRepository implements PracticeAttemptRepository {

    private static final String ATTEMPT_COLUMNS =
            "attempt_id, session_id, learner_id, answer_text, evaluation_status, submitted_at, "
                    + "rubric_version, evaluation_result_json";

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcPracticeAttemptRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public PracticeAttempt submit(String learnerId, PracticeSession session, String answerText) {
        String attemptId = UUID.randomUUID().toString();
        try {
            jdbcTemplate.update(
                    "INSERT INTO practice_attempts (attempt_id, session_id, learner_id, answer_text) "
                            + "VALUES (:attemptId, :sessionId, :learnerId, :answerText)",
                    new MapSqlParameterSource()
                            .addValue("attemptId", attemptId)
                            .addValue("sessionId", session.sessionId())
                            .addValue("learnerId", learnerId)
                            .addValue("answerText", answerText));
            jdbcTemplate.update(
                    "UPDATE practice_sessions SET status = 'SUBMITTED', attempt_count = attempt_count + 1 "
                            + "WHERE session_id = :sessionId AND learner_id = :learnerId AND status = 'IN_PROGRESS'",
                    new MapSqlParameterSource()
                            .addValue("sessionId", session.sessionId())
                            .addValue("learnerId", learnerId));
        } catch (DuplicateKeyException exception) {
            throw new IllegalStateException("Practice answer has already been submitted");
        }
        return findBySessionAndLearner(session.sessionId(), learnerId).orElseThrow();
    }

    @Override
    public Optional<PracticeAttempt> findBySessionAndLearner(String sessionId, String learnerId) {
        return jdbcTemplate
                .query(
                        "SELECT " + ATTEMPT_COLUMNS
                                + " FROM practice_attempts WHERE session_id = :sessionId AND learner_id = :learnerId",
                        new MapSqlParameterSource()
                                .addValue("sessionId", sessionId)
                                .addValue("learnerId", learnerId),
                        (resultSet, rowNumber) -> map(resultSet))
                .stream()
                .findFirst();
    }

    @Override
    public List<PracticeAttempt> findHistory(String sessionId, String learnerId) {
        return jdbcTemplate.query(
                "WITH RECURSIVE session_chain (session_id, parent_session_id) AS ("
                        + "SELECT session_id, parent_session_id FROM practice_sessions "
                        + "WHERE session_id = :sessionId AND learner_id = :learnerId "
                        + "UNION ALL "
                        + "SELECT parent.session_id, parent.parent_session_id FROM practice_sessions parent "
                        + "JOIN session_chain child ON child.parent_session_id = parent.session_id "
                        + "WHERE parent.learner_id = :learnerId) "
                        + "SELECT " + ATTEMPT_COLUMNS + " FROM practice_attempts "
                        + "WHERE session_id IN (SELECT session_id FROM session_chain) ORDER BY submitted_at",
                new MapSqlParameterSource().addValue("sessionId", sessionId).addValue("learnerId", learnerId),
                (resultSet, rowNumber) -> map(resultSet));
    }

    private static PracticeAttempt map(ResultSet resultSet) throws SQLException {
        return new PracticeAttempt(
                resultSet.getString("attempt_id"),
                resultSet.getString("session_id"),
                resultSet.getString("learner_id"),
                resultSet.getString("answer_text"),
                resultSet.getString("evaluation_status"),
                resultSet.getObject("submitted_at", OffsetDateTime.class),
                resultSet.getString("rubric_version"),
                resultSet.getString("evaluation_result_json"));
    }
}
