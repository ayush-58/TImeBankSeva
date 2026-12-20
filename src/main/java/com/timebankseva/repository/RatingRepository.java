package com.timebankseva.repository;

import com.timebankseva.model.Rating;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;

@Repository
public class RatingRepository {
    private final JdbcTemplate jdbc;

    private final RowMapper<Rating> ratingMapper = (rs, rowNum) -> {
        Rating r = new Rating();
        r.setId(rs.getLong("id"));
        r.setRequestId(rs.getLong("request_id"));
        r.setRaterId(rs.getLong("rater_id"));
        r.setRaterName(rs.getString("rater_name"));
        r.setRateeId(rs.getLong("ratee_id"));
        r.setRateeName(rs.getString("ratee_name"));
        r.setScore(rs.getInt("score"));
        r.setComment(rs.getString("comment"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) r.setCreatedAt(ts.toInstant());
        return r;
    };

    public RatingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insertOrUpdate(Long requestId, Long raterId, Long rateeId, int score, String comment) {
        jdbc.update("""
            INSERT INTO ratings (request_id, rater_id, ratee_id, score, comment)
            VALUES (?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE score = VALUES(score), comment = VALUES(comment)
            """, requestId, raterId, rateeId, score, comment != null ? comment : "");
    }

    public List<Rating> findByRateeId(Long rateeId) {
        String sql = """
            SELECT r.*, rater.full_name AS rater_name, ratee.full_name AS ratee_name
            FROM ratings r
            JOIN users rater ON rater.id = r.rater_id
            JOIN users ratee ON ratee.id = r.ratee_id
            WHERE r.ratee_id = ?
            ORDER BY r.created_at DESC
            """;
        return jdbc.query(sql, ratingMapper, rateeId);
    }

    public long countAll() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM ratings", Long.class);
        return count != null ? count : 0L;
    }
}
