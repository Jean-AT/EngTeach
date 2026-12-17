package com.engteach.question;

import com.engteach.profile.CareerRole;
import com.engteach.profile.PracticeMode;
import com.engteach.profile.Seniority;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public final class JdbcQuestionRepository implements QuestionRepository {

    private static final String FIND_ACTIVE_SQL =
            """
            SELECT question_id, prompt, category, career_role, seniority, technology, difficulty,
                   expected_competencies, practice_mode, answer_guidance
            FROM interview_questions
            WHERE active = TRUE
              AND (:category IS NULL OR category = :category)
              AND (:role IS NULL OR career_role = :role)
              AND (:seniority IS NULL OR seniority = :seniority)
              AND (:technology IS NULL OR LOWER(technology) = LOWER(:technology))
              AND (:difficulty IS NULL OR difficulty = :difficulty)
              AND (:practiceMode IS NULL OR practice_mode = :practiceMode)
            ORDER BY question_id
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcQuestionRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<InterviewQuestion> findActive(QuestionFilter filter) {
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("category", value(filter.category()))
                .addValue("role", value(filter.role()))
                .addValue("seniority", value(filter.seniority()))
                .addValue("technology", filter.technology())
                .addValue("difficulty", value(filter.difficulty()))
                .addValue("practiceMode", value(filter.practiceMode()));
        return jdbcTemplate.query(
                FIND_ACTIVE_SQL,
                parameters,
                (resultSet, rowNumber) -> new InterviewQuestion(
                        resultSet.getString("question_id"),
                        resultSet.getString("prompt"),
                        QuestionCategory.valueOf(resultSet.getString("category")),
                        CareerRole.valueOf(resultSet.getString("career_role")),
                        Seniority.valueOf(resultSet.getString("seniority")),
                        resultSet.getString("technology"),
                        QuestionDifficulty.valueOf(resultSet.getString("difficulty")),
                        List.of(resultSet.getString("expected_competencies").split(";")),
                        PracticeMode.valueOf(resultSet.getString("practice_mode")),
                        resultSet.getString("answer_guidance")));
    }

    @Override
    public Optional<InterviewQuestion> findActiveById(String questionId) {
        return findActive(new QuestionFilter(null, null, null, null, null, null)).stream()
                .filter(question -> question.id().equals(questionId))
                .findFirst();
    }

    private static String value(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
