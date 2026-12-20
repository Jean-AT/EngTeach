package com.engteach.profile;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcLearnerProfileRepository implements LearnerProfileRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper json;

    public JdbcLearnerProfileRepository(NamedParameterJdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public Optional<LearnerProfile> findByLearnerId(String learnerId) {
        return jdbc
                .query(
                        """
                SELECT career_role, seniority, technologies, english_level, goals, preferred_practice_mode
                FROM learner_profiles WHERE learner_id = :id
                """,
                        new MapSqlParameterSource("id", learnerId),
                        (row, index) -> new LearnerProfile(
                                learnerId,
                                CareerRole.valueOf(row.getString("career_role")),
                                Seniority.valueOf(row.getString("seniority")),
                                technologies(row.getString("technologies")),
                                EnglishLevel.valueOf(row.getString("english_level")),
                                row.getString("goals"),
                                PracticeMode.valueOf(row.getString("preferred_practice_mode"))))
                .stream()
                .findFirst();
    }

    @Override
    @Transactional
    public void create(LearnerProfile profile) {
        var values = parameters(profile);
        jdbc.update("INSERT INTO learners (learner_id) VALUES (:id) ON CONFLICT DO NOTHING", values);
        jdbc.update(
                """
                INSERT INTO learner_profiles
                    (learner_id, career_role, seniority, technologies, english_level, goals, preferred_practice_mode)
                VALUES (:id, :role, :seniority, :technologies, :level, :goals, :mode)
                """,
                values);
    }

    @Override
    public boolean update(LearnerProfile profile) {
        return jdbc.update(
                        """
                UPDATE learner_profiles SET career_role = :role, seniority = :seniority, technologies = :technologies,
                    english_level = :level, goals = :goals, preferred_practice_mode = :mode, updated_at = CURRENT_TIMESTAMP
                WHERE learner_id = :id
                """,
                        parameters(profile))
                == 1;
    }

    private MapSqlParameterSource parameters(LearnerProfile profile) {
        return new MapSqlParameterSource("id", profile.learnerId())
                .addValue("role", profile.careerRole().name())
                .addValue("seniority", profile.seniority().name())
                .addValue(
                        "technologies", json.valueToTree(profile.technologies()).toString())
                .addValue("level", profile.englishLevel().name())
                .addValue("goals", profile.goals())
                .addValue("mode", profile.preferredPracticeMode().name());
    }

    private List<String> technologies(String encoded) {
        try {
            return List.of(json.readValue(encoded, String[].class));
        } catch (JsonProcessingException invalid) {
            throw new IllegalStateException("Stored technologies are invalid");
        }
    }
}
