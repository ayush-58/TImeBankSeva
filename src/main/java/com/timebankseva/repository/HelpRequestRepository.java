package com.timebankseva.repository;

import com.timebankseva.model.HelpRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class HelpRequestRepository implements CrudRepository<HelpRequest, Long> {
    private final JdbcTemplate jdbc;

    private final RowMapper<HelpRequest> requestMapper = (rs, rowNum) -> {
        HelpRequest hr = new HelpRequest();
        hr.setId(rs.getLong("id"));
        hr.setRequesterId(rs.getLong("requester_id"));
        hr.setRequesterName(rs.getString("requester_name"));
        hr.setRequesterRole(rs.getString("requester_role"));
        long volId = rs.getLong("volunteer_id");
        hr.setVolunteerId(rs.wasNull() ? null : volId);
        hr.setVolunteerName(rs.getString("volunteer_name"));
        hr.setTitle(rs.getString("title"));
        hr.setDescription(rs.getString("description"));
        hr.setCategory(rs.getString("category"));
        hr.setArea(rs.getString("area"));
        Date d = rs.getDate("scheduled_date");
        if (d != null) hr.setScheduledDate(d.toLocalDate());
        hr.setDurationHours(rs.getBigDecimal("duration_hours"));
        hr.setStatus(rs.getString("status"));
        hr.setRequesterConfirmed(rs.getBoolean("requester_confirmed"));
        hr.setVolunteerConfirmed(rs.getBoolean("volunteer_confirmed"));
        hr.setDisputeReason(rs.getString("dispute_reason"));
        Timestamp c = rs.getTimestamp("created_at");
        if (c != null) hr.setCreatedAt(c.toInstant());
        Timestamp u = rs.getTimestamp("updated_at");
        if (u != null) hr.setUpdatedAt(u.toInstant());
        return hr;
    };

    private static final String BASE_SELECT = """
        SELECT hr.*,
               req.full_name AS requester_name,
               req.role AS requester_role,
               vol.full_name AS volunteer_name
        FROM help_requests hr
        JOIN users req ON req.id = hr.requester_id
        LEFT JOIN users vol ON vol.id = hr.volunteer_id
        """;

    public HelpRequestRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<HelpRequest> findById(Long id) {
        List<HelpRequest> list = jdbc.query(BASE_SELECT + " WHERE hr.id = ?", requestMapper, id);
        return list.stream().findFirst();
    }

    public List<HelpRequest> findFiltered(String category, String area, LocalDate date, String keyword, String status) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (category != null && !category.isBlank()) {
            sql.append(" AND hr.category = ? ");
            params.add(category.trim().toUpperCase());
        }
        if (area != null && !area.isBlank()) {
            sql.append(" AND LOWER(hr.area) LIKE LOWER(?) ");
            params.add("%" + area.trim() + "%");
        }
        if (date != null) {
            sql.append(" AND hr.scheduled_date = ? ");
            params.add(Date.valueOf(date));
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(hr.title) LIKE LOWER(?) OR LOWER(hr.description) LIKE LOWER(?)) ");
            String kw = "%" + keyword.trim() + "%";
            params.add(kw);
            params.add(kw);
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND hr.status = ? ");
            params.add(status.trim().toUpperCase());
        }

        sql.append(" ORDER BY hr.scheduled_date ASC, hr.created_at DESC ");
        return jdbc.query(sql.toString(), requestMapper, params.toArray());
    }

    public List<HelpRequest> findByMember(Long userId) {
        String sql = BASE_SELECT + " WHERE hr.requester_id = ? OR hr.volunteer_id = ? ORDER BY hr.updated_at DESC";
        return jdbc.query(sql, requestMapper, userId, userId);
    }

    public List<HelpRequest> findAll() {
        return jdbc.query(BASE_SELECT + " ORDER BY hr.created_at DESC", requestMapper);
    }

    public long countAll() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM help_requests", Long.class);
        return count != null ? count : 0L;
    }

    public Long insert(HelpRequest hr) {
        String sql = """
            INSERT INTO help_requests (requester_id, title, description, category, area, scheduled_date, duration_hours, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, 'OPEN')
            """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, hr.getRequesterId());
            ps.setString(2, hr.getTitle());
            ps.setString(3, hr.getDescription());
            ps.setString(4, hr.getCategory());
            ps.setString(5, hr.getArea());
            ps.setDate(6, Date.valueOf(hr.getScheduledDate()));
            ps.setBigDecimal(7, hr.getDurationHours());
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    public int acceptRequest(Long requestId, Long volunteerId) {
        return jdbc.update(
                "UPDATE help_requests SET volunteer_id = ?, status = 'ACCEPTED' WHERE id = ? AND status = 'OPEN' AND volunteer_id IS NULL",
                volunteerId, requestId
        );
    }

    public void markRequesterConfirmed(Long requestId) {
        jdbc.update("UPDATE help_requests SET requester_confirmed = TRUE WHERE id = ?", requestId);
    }

    public void markVolunteerConfirmed(Long requestId) {
        jdbc.update("UPDATE help_requests SET volunteer_confirmed = TRUE WHERE id = ?", requestId);
    }

    public void updateStatus(Long requestId, String status) {
        jdbc.update("UPDATE help_requests SET status = ? WHERE id = ?", status, requestId);
    }

    public void markDisputed(Long requestId, String reason) {
        jdbc.update("UPDATE help_requests SET status = 'DISPUTED', dispute_reason = ? WHERE id = ?", reason, requestId);
    }

    public void resolveDispute(Long requestId, String finalStatus, String resolutionNote) {
        jdbc.update("UPDATE help_requests SET status = ?, dispute_reason = ? WHERE id = ?", finalStatus, resolutionNote, requestId);
    }
}
