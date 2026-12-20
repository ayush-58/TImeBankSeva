package com.timebankseva.repository;

import com.timebankseva.model.Skill;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class SkillRepository {
    private final JdbcTemplate jdbc;

    private final RowMapper<Skill> skillMapper = (rs, rowNum) -> new Skill(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("category"),
            null
    );

    private final RowMapper<Skill> memberSkillMapper = (rs, rowNum) -> new Skill(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("category"),
            rs.getString("proficiency")
    );

    public SkillRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Skill> findAllSkills() {
        return jdbc.query("SELECT id, name, category FROM skills ORDER BY category, name", skillMapper);
    }

    public Optional<Skill> findByName(String name) {
        List<Skill> list = jdbc.query("SELECT id, name, category FROM skills WHERE LOWER(name) = LOWER(?)", skillMapper, name);
        return list.stream().findFirst();
    }

    public Long insertSkillIfAbsent(String name, String category) {
        Optional<Skill> existing = findByName(name);
        if (existing.isPresent()) {
            return existing.get().getId();
        }
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement("INSERT INTO skills (name, category) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, name);
            ps.setString(2, category);
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    public List<Skill> findSkillsForUser(Long userId) {
        String sql = """
            SELECT s.id, s.name, s.category, ms.proficiency
            FROM member_skills ms
            JOIN skills s ON s.id = ms.skill_id
            WHERE ms.user_id = ?
            ORDER BY s.name
            """;
        return jdbc.query(sql, memberSkillMapper, userId);
    }

    public void addMemberSkill(Long userId, Long skillId, String proficiency) {
        jdbc.update("""
            INSERT INTO member_skills (user_id, skill_id, proficiency)
            VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE proficiency = VALUES(proficiency)
            """, userId, skillId, proficiency != null ? proficiency : "INTERMEDIATE");
    }

    public void removeMemberSkill(Long userId, Long skillId) {
        jdbc.update("DELETE FROM member_skills WHERE user_id = ? AND skill_id = ?", userId, skillId);
    }
}
