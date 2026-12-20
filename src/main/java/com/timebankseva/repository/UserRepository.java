package com.timebankseva.repository;

import com.timebankseva.model.CommunityMember;
import com.timebankseva.model.MemberFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class UserRepository implements CrudRepository<CommunityMember, Long> {
    private final JdbcTemplate jdbc;

    private final RowMapper<CommunityMember> memberMapper = (rs, rowNum) -> {
        CommunityMember member = MemberFactory.create(rs.getString("role"));
        member.setId(rs.getLong("id"));
        member.setFullName(rs.getString("full_name"));
        member.setEmail(rs.getString("email"));
        member.setPasswordHash(rs.getString("password_hash"));
        member.setArea(rs.getString("area"));
        member.setBio(rs.getString("bio"));
        member.setVerified(rs.getBoolean("verified"));
        member.setPhone(rs.getString("phone"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            member.setCreatedAt(ts.toInstant());
        }
        try {
            member.setAverageRating(rs.getDouble("avg_rating"));
        } catch (Exception ignored) {
            member.setAverageRating(0.0);
        }
        return member;
    };

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<CommunityMember> findById(Long id) {
        String sql = """
            SELECT u.*, COALESCE((SELECT AVG(r.score) FROM ratings r WHERE r.ratee_id = u.id), 0) AS avg_rating
            FROM users u WHERE u.id = ?
            """;
        List<CommunityMember> list = jdbc.query(sql, memberMapper, id);
        return list.stream().findFirst();
    }

    public Optional<CommunityMember> findByEmail(String email) {
        String sql = """
            SELECT u.*, COALESCE((SELECT AVG(r.score) FROM ratings r WHERE r.ratee_id = u.id), 0) AS avg_rating
            FROM users u WHERE LOWER(u.email) = LOWER(?)
            """;
        List<CommunityMember> list = jdbc.query(sql, memberMapper, email);
        return list.stream().findFirst();
    }

    public List<CommunityMember> findAll() {
        String sql = """
            SELECT u.*, COALESCE((SELECT AVG(r.score) FROM ratings r WHERE r.ratee_id = u.id), 0) AS avg_rating
            FROM users u ORDER BY u.created_at DESC, u.id ASC
            """;
        return jdbc.query(sql, memberMapper);
    }

    public long countAll() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class);
        return count != null ? count : 0L;
    }

    public Long insert(CommunityMember member) {
        String sql = """
            INSERT INTO users (full_name, email, password_hash, role, area, bio, verified, phone)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, member.getFullName());
            ps.setString(2, member.getEmail());
            ps.setString(3, member.getPasswordHash());
            ps.setString(4, member.getRole().name());
            ps.setString(5, member.getArea());
            ps.setString(6, member.getBio() != null ? member.getBio() : "");
            ps.setBoolean(7, member.isVerified());
            ps.setString(8, member.getPhone() != null ? member.getPhone() : "");
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    public void updateProfile(Long userId, String fullName, String area, String bio, String phone) {
        jdbc.update(
                "UPDATE users SET full_name = ?, area = ?, bio = ?, phone = ? WHERE id = ?",
                fullName, area, bio, phone, userId
        );
    }

    public void updateVerified(Long userId, boolean verified) {
        jdbc.update("UPDATE users SET verified = ? WHERE id = ?", verified, userId);
    }
}
