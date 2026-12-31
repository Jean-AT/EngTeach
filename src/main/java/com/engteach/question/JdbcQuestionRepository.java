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

    private static final String ACTIVE_QUESTIONS =
            """
            SELECT question_id, prompt, category, career_role, seniority, technology, difficulty,
                   expected_competencies, practice_mode, answer_guidance
            FROM interview_questions
            WHERE active = TRUE
            """;

    private static final String FIND_ACTIVE_SQL = ACTIVE_QUESTIONS
            + """
              AND category = COALESCE(:category, category)
              AND career_role = COALESCE(:role, career_role)
              AND seniority = COALESCE(:seniority, seniority)
              AND LOWER(technology) = LOWER(COALESCE(:technology, technology))
              AND difficulty = COALESCE(:difficulty, difficulty)
              AND (practice_mode = COALESCE(:practiceMode, practice_mode) OR practice_mode = 'BOTH')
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
        return query(FIND_ACTIVE_SQL, parameters);
    }

    @Override
    public Optional<InterviewQuestion> findActiveById(String questionId) {
        return query(ACTIVE_QUESTIONS + "AND question_id = :id", new MapSqlParameterSource("id", questionId)).stream()
                .findFirst();
    }

    private List<InterviewQuestion> query(String sql, MapSqlParameterSource parameters) {
        return jdbcTemplate.query(
                sql,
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

    private static String value(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
