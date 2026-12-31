package com.engteach.session;

import com.engteach.profile.PracticeMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcPracticeAttemptRepository implements PracticeAttemptRepository {

    private static final String ATTEMPTS =
            """
        SELECT a.attempt_id, a.session_id, a.learner_id, a.answer_text, a.evaluation_status,
               a.submitted_at, a.rubric_version, a.evaluation_result_json, a.duration_millis,
               q.prompt AS question_prompt, q.category AS question_category, s.practice_mode,
               s.question_id, s.attempt_number, s.parent_session_id
        FROM practice_attempts a
        JOIN practice_sessions s ON s.session_id = a.session_id AND s.learner_id = a.learner_id
        JOIN interview_questions q ON q.question_id = s.question_id
        WHERE a.learner_id = :learnerId
        """;

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcPracticeAttemptRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public PracticeAttempt submit(String learnerId, PracticeSession session, AnswerRequest answer) {
        PracticeMode mode = answer.practiceMode() == null ? session.practiceMode() : answer.practiceMode();
        var values = parameters(session.sessionId(), learnerId)
                .addValue("attemptId", UUID.randomUUID().toString())
                .addValue("mode", mode == PracticeMode.BOTH ? "TYPED" : mode.name())
                .addValue("duration", answer.durationMillis())
                .addValue("text", answer.text());
        int updated = jdbc.update(
                """
                UPDATE practice_sessions SET status = 'SUBMITTED', attempt_count = attempt_count + 1,
                    practice_mode = :mode
                WHERE session_id = :sessionId AND learner_id = :learnerId AND status = 'IN_PROGRESS'
                """,
                values);
        if (updated != 1) {
            throw new IllegalStateException("Practice session is already closed");
        }
        jdbc.update(
                """
                INSERT INTO practice_attempts (attempt_id, session_id, learner_id, answer_text, duration_millis)
                VALUES (:attemptId, :sessionId, :learnerId, :text, :duration)
                """,
                values);
        return findBySessionAndLearner(session.sessionId(), learnerId).orElseThrow();
    }

    @Override
    @Transactional
    public PracticeAttempt saveFeedback(PracticeAttempt attempt, String json) {
        var values = parameters(attempt.sessionId(), attempt.learnerId())
                .addValue("json", json)
                .addValue("previous", attempt.evaluationResultJson());
        // Commit only if this is still the version we evaluated. Never hold a lock during an AI call.
        int updated = jdbc.update(
                """
                UPDATE practice_attempts SET evaluation_status = 'COMPLETED', evaluation_result_json = :json
                WHERE session_id = :sessionId AND learner_id = :learnerId
                  AND evaluation_result_json IS NOT DISTINCT FROM :previous
                """,
                values);
        if (updated == 1) {
            jdbc.update(
                    """
                    UPDATE practice_sessions SET status = 'COMPLETED', completed_at = CURRENT_TIMESTAMP
                    WHERE session_id = :sessionId AND learner_id = :learnerId AND status = 'SUBMITTED'
                    """,
                    values);
        }
        return findBySessionAndLearner(attempt.sessionId(), attempt.learnerId()).orElseThrow();
    }

    @Override
    public Optional<PracticeAttempt> findBySessionAndLearner(String sessionId, String learnerId) {
        return jdbc
                .query(
                        ATTEMPTS + "AND a.session_id = :sessionId",
                        parameters(sessionId, learnerId),
                        (row, index) -> map(row))
                .stream()
                .findFirst();
    }

    @Override
    public List<PracticeAttempt> findHistory(String sessionId, String learnerId) {
        return jdbc.query(
                """
                WITH RECURSIVE session_chain (session_id, parent_session_id) AS (
                  SELECT session_id, parent_session_id FROM practice_sessions
                  WHERE session_id = :sessionId AND learner_id = :learnerId
                  UNION ALL
                  SELECT parent.session_id, parent.parent_session_id FROM practice_sessions parent
                  JOIN session_chain child ON child.parent_session_id = parent.session_id
                  WHERE parent.learner_id = :learnerId
                )
                """
                        + ATTEMPTS
                        + "AND a.session_id IN (SELECT session_id FROM session_chain) ORDER BY s.attempt_number",
                parameters(sessionId, learnerId),
                (row, index) -> map(row));
    }

    @Override
    public List<PracticeAttempt> findHistory(String learnerId) {
        return jdbc.query(
                ATTEMPTS + "ORDER BY a.submitted_at DESC, a.attempt_id",
                new MapSqlParameterSource("learnerId", learnerId),
                (row, index) -> map(row));
    }

    private static MapSqlParameterSource parameters(String sessionId, String learnerId) {
        return new MapSqlParameterSource("sessionId", sessionId).addValue("learnerId", learnerId);
    }

    private static PracticeAttempt map(ResultSet row) throws SQLException {
        return new PracticeAttempt(
                row.getString("attempt_id"),
                row.getString("session_id"),
                row.getString("learner_id"),
                row.getString("answer_text"),
                row.getString("evaluation_status"),
                row.getObject("submitted_at", OffsetDateTime.class),
                row.getString("rubric_version"),
                row.getString("evaluation_result_json"),
                row.getString("question_prompt"),
                row.getString("question_category"),
                row.getString("practice_mode"),
                row.getString("question_id"),
                row.getInt("attempt_number"),
                row.getString("parent_session_id"),
                row.getObject("duration_millis", Integer.class));
    }
}
