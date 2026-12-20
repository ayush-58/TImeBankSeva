package com.timebankseva.jdbc;

import com.timebankseva.exception.BusinessRuleException;
import com.timebankseva.exception.UnauthorizedException;
import com.timebankseva.model.*;
import com.timebankseva.service.DefaultMatchScoringStrategy;
import com.timebankseva.service.MatchScoringStrategy;
import com.timebankseva.util.AppConstants;
import com.timebankseva.util.BackgroundAuditLogger;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/**
 * Pure JDBC Data Access Object using {@link Connection}, {@link PreparedStatement},
 * {@link ResultSet}, and manual transaction management ({@code setAutoCommit(false)},
 * {@code commit()}, {@code rollback()}).
 * Used directly by the Java Swing Desktop GUI ({@code TimeBankSwingApp}).
 */
public class TimeBankJdbcDao {
    private final String url;
    private final String user;
    private final String password;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final MatchScoringStrategy matchStrategy = new DefaultMatchScoringStrategy();

    public TimeBankJdbcDao() {
        this(System.getenv().getOrDefault("DB_URL", AppConstants.DEFAULT_DB_URL),
             System.getenv().getOrDefault("DB_USERNAME", AppConstants.DEFAULT_DB_USER),
             System.getenv().getOrDefault("DB_PASSWORD", ""));
    }

    public TimeBankJdbcDao(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    private Connection openConn() throws SQLException {
        return JdbcDatabaseManager.getConnection(url, user, password);
    }

    public boolean testConnection() throws SQLException {
        try (Connection c = openConn();
             PreparedStatement ps = c.prepareStatement("SELECT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getInt(1) == 1;
        }
    }

    public CommunityMember authenticate(String email, String plainPassword) throws SQLException {
        String sql = """
            SELECT u.*, COALESCE((SELECT AVG(r.score) FROM ratings r WHERE r.ratee_id = u.id), 0) AS avg_rating
            FROM users u WHERE LOWER(u.email) = LOWER(?)
            """;
        try (Connection c = openConn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new UnauthorizedException("No member found with that email address.");
                }
                CommunityMember member = mapMember(rs);
                if (!encoder.matches(plainPassword, member.getPasswordHash())) {
                    throw new UnauthorizedException("Incorrect password. Demo accounts use: Seva@2026");
                }
                member.setSkills(loadSkills(c, member.getId()));
                BackgroundAuditLogger.getInstance().logEvent(member.getEmail(), "SWING_LOGIN", "role=" + member.getRole());
                return member;
            }
        }
    }

    public CommunityMember registerMember(String fullName, String email, String plainPassword,
                                          Role role, String area, String bio) throws SQLException {
        if (role == Role.COORDINATOR) {
            throw new BusinessRuleException("Coordinator accounts cannot be self-registered.");
        }
        try (Connection c = openConn()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement chk = c.prepareStatement("SELECT id FROM users WHERE LOWER(email)=LOWER(?)")) {
                    chk.setString(1, email.trim());
                    try (ResultSet rs = chk.executeQuery()) {
                        if (rs.next()) throw new BusinessRuleException("An account with this email already exists.");
                    }
                }
                long userId;
                String ins = "INSERT INTO users (full_name, email, password_hash, role, area, bio, verified, phone) VALUES (?,?,?,?,?,?,?,?)";
                try (PreparedStatement ps = c.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, fullName.trim());
                    ps.setString(2, email.trim().toLowerCase());
                    ps.setString(3, encoder.encode(plainPassword));
                    ps.setString(4, role.name());
                    ps.setString(5, area.trim());
                    ps.setString(6, bio != null ? bio.trim() : "");
                    ps.setBoolean(7, role == Role.SENIOR);
                    ps.setString(8, "");
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Failed to obtain generated user ID.");
                        userId = keys.getLong(1);
                    }
                }
                try (PreparedStatement ws = c.prepareStatement("INSERT INTO wallets (user_id, available_credits, held_credits) VALUES (?, ?, 0.00)")) {
                    ws.setLong(1, userId);
                    ws.setBigDecimal(2, AppConstants.WELCOME_CREDITS);
                    ws.executeUpdate();
                }
                try (PreparedStatement tx = c.prepareStatement(
                        "INSERT INTO wallet_transactions (user_id, request_id, tx_type, amount, balance_after, description) VALUES (?,NULL,'WELCOME_BONUS',?,?,?)")) {
                    tx.setLong(1, userId);
                    tx.setBigDecimal(2, AppConstants.WELCOME_CREDITS);
                    tx.setBigDecimal(3, AppConstants.WELCOME_CREDITS);
                    tx.setString(4, "Welcome time credits on joining TimeBank Seva");
                    tx.executeUpdate();
                }
                c.commit();
                BackgroundAuditLogger.getInstance().logEvent(email, "SWING_REGISTER", "role=" + role);
                return findMemberById(userId);
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public CommunityMember findMemberById(long id) throws SQLException {
        String sql = """
            SELECT u.*, COALESCE((SELECT AVG(r.score) FROM ratings r WHERE r.ratee_id = u.id), 0) AS avg_rating
            FROM users u WHERE u.id = ?
            """;
        try (Connection c = openConn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new BusinessRuleException("Member not found: #" + id);
                CommunityMember m = mapMember(rs);
                m.setSkills(loadSkills(c, id));
                return m;
            }
        }
    }

    public List<CommunityMember> findAllMembers() throws SQLException {
        String sql = """
            SELECT u.*, COALESCE((SELECT AVG(r.score) FROM ratings r WHERE r.ratee_id = u.id), 0) AS avg_rating
            FROM users u ORDER BY u.id ASC
            """;
        List<CommunityMember> list = new ArrayList<>();
        try (Connection c = openConn();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CommunityMember m = mapMember(rs);
                m.setSkills(loadSkills(c, m.getId()));
                list.add(m);
            }
        }
        return list;
    }

    public Wallet getWallet(long userId) throws SQLException {
        try (Connection c = openConn();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM wallets WHERE user_id = ?")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new BusinessRuleException("Wallet not found for user #" + userId);
                Wallet w = new Wallet();
                w.setId(rs.getLong("id"));
                w.setUserId(rs.getLong("user_id"));
                w.setAvailableCredits(rs.getBigDecimal("available_credits"));
                w.setHeldCredits(rs.getBigDecimal("held_credits"));
                Timestamp ts = rs.getTimestamp("updated_at");
                if (ts != null) w.setUpdatedAt(ts.toInstant());
                return w;
            }
        }
    }

    public List<WalletTransaction> getTransactions(long userId) throws SQLException {
        List<WalletTransaction> list = new ArrayList<>();
        try (Connection c = openConn();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT * FROM wallet_transactions WHERE user_id = ? ORDER BY created_at DESC, id DESC")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    WalletTransaction tx = new WalletTransaction();
                    tx.setId(rs.getLong("id"));
                    tx.setUserId(rs.getLong("user_id"));
                    long reqId = rs.getLong("request_id");
                    tx.setRequestId(rs.wasNull() ? null : reqId);
                    tx.setTxType(rs.getString("tx_type"));
                    tx.setAmount(rs.getBigDecimal("amount"));
                    tx.setBalanceAfter(rs.getBigDecimal("balance_after"));
                    tx.setDescription(rs.getString("description"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) tx.setCreatedAt(ts.toInstant());
                    list.add(tx);
                }
            }
        }
        return list;
    }

    public List<HelpRequest> searchOpenRequests(CommunityMember viewer, String category, String area, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder("""
            SELECT hr.*, req.full_name AS requester_name, req.role AS requester_role, vol.full_name AS volunteer_name
            FROM help_requests hr
            JOIN users req ON req.id = hr.requester_id
            LEFT JOIN users vol ON vol.id = hr.volunteer_id
            WHERE hr.status = 'OPEN'
            """);
        List<Object> params = new ArrayList<>();
        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
            sql.append(" AND hr.category = ? ");
            params.add(category.trim().toUpperCase());
        }
        if (area != null && !area.isBlank()) {
            sql.append(" AND LOWER(hr.area) LIKE LOWER(?) ");
            params.add("%" + area.trim() + "%");
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(hr.title) LIKE LOWER(?) OR LOWER(hr.description) LIKE LOWER(?)) ");
            String kw = "%" + keyword.trim() + "%";
            params.add(kw);
            params.add(kw);
        }
        sql.append(" ORDER BY hr.scheduled_date ASC, hr.id DESC ");

        List<HelpRequest> out = new ArrayList<>();
        try (Connection c = openConn();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    HelpRequest hr = mapRequest(rs);
                    hr.setMatchScore(matchStrategy.scoreMatch(viewer, hr, null));
                    hr.setMatchReason(matchStrategy.explainMatch(viewer, hr, null));
                    out.add(hr);
                }
            }
        }
        out.sort(Comparator.comparingInt(HelpRequest::getMatchScore).reversed());
        return out;
    }

    public List<HelpRequest> getMyRequests(long userId) throws SQLException {
        String sql = """
            SELECT hr.*, req.full_name AS requester_name, req.role AS requester_role, vol.full_name AS volunteer_name
            FROM help_requests hr
            JOIN users req ON req.id = hr.requester_id
            LEFT JOIN users vol ON vol.id = hr.volunteer_id
            WHERE hr.requester_id = ? OR hr.volunteer_id = ?
            ORDER BY hr.updated_at DESC, hr.id DESC
            """;
        List<HelpRequest> out = new ArrayList<>();
        try (Connection c = openConn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(mapRequest(rs));
            }
        }
        return out;
    }

    public long createRequest(long requesterId, String title, String description, RequestCategory category,
                              String area, LocalDate date, BigDecimal duration) throws SQLException {
        if (duration.compareTo(AppConstants.MIN_DURATION_HOURS) < 0) {
            throw new BusinessRuleException("Minimum duration is 0.5 hours.");
        }
        BigDecimal max = BigDecimal.valueOf(category.getMaxDurationHours());
        if (duration.compareTo(max) > 0) {
            throw new BusinessRuleException(category.getDisplayName() + " cannot exceed " + max + " hours.");
        }

        try (Connection c = openConn()) {
            c.setAutoCommit(false);
            try {
                BigDecimal avail, held;
                try (PreparedStatement ws = c.prepareStatement(
                        "SELECT available_credits, held_credits FROM wallets WHERE user_id = ? FOR UPDATE")) {
                    ws.setLong(1, requesterId);
                    try (ResultSet rs = ws.executeQuery()) {
                        if (!rs.next()) throw new BusinessRuleException("Wallet missing.");
                        avail = rs.getBigDecimal("available_credits");
                        held = rs.getBigDecimal("held_credits");
                    }
                }
                if (avail.compareTo(duration) < 0) {
                    throw new BusinessRuleException("Insufficient available credits. Available: " + avail + ", Needed: " + duration);
                }
                long reqId;
                String ins = "INSERT INTO help_requests (requester_id, title, description, category, area, scheduled_date, duration_hours, status) VALUES (?,?,?,?,?,?,?,'OPEN')";
                try (PreparedStatement ps = c.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setLong(1, requesterId);
                    ps.setString(2, title.trim());
                    ps.setString(3, description.trim());
                    ps.setString(4, category.name());
                    ps.setString(5, area.trim());
                    ps.setDate(6, java.sql.Date.valueOf(date));
                    ps.setBigDecimal(7, duration);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Failed to get request ID.");
                        reqId = keys.getLong(1);
                    }
                }
                BigDecimal newAvail = avail.subtract(duration);
                BigDecimal newHeld = held.add(duration);
                try (PreparedStatement uw = c.prepareStatement("UPDATE wallets SET available_credits=?, held_credits=? WHERE user_id=?")) {
                    uw.setBigDecimal(1, newAvail);
                    uw.setBigDecimal(2, newHeld);
                    uw.setLong(3, requesterId);
                    uw.executeUpdate();
                }
                try (PreparedStatement tx = c.prepareStatement(
                        "INSERT INTO wallet_transactions (user_id, request_id, tx_type, amount, balance_after, description) VALUES (?,?,'HOLD',?,?,?)")) {
                    tx.setLong(1, requesterId);
                    tx.setLong(2, reqId);
                    tx.setBigDecimal(3, duration.negate());
                    tx.setBigDecimal(4, newAvail);
                    tx.setString(5, "Credits held for request: " + title.trim());
                    tx.executeUpdate();
                }
                c.commit();
                return reqId;
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public void acceptRequest(long requestId, CommunityMember volunteer) throws SQLException {
        try (Connection c = openConn()) {
            c.setAutoCommit(false);
            try {
                long requesterId;
                String categoryStr, status;
                Long volId;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT requester_id, volunteer_id, category, status FROM help_requests WHERE id=? FOR UPDATE")) {
                    ps.setLong(1, requestId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new BusinessRuleException("Request not found.");
                        requesterId = rs.getLong("requester_id");
                        long v = rs.getLong("volunteer_id");
                        volId = rs.wasNull() ? null : v;
                        categoryStr = rs.getString("category");
                        status = rs.getString("status");
                    }
                }
                if (!"OPEN".equals(status) || volId != null) {
                    throw new BusinessRuleException("Request is already accepted or no longer open.");
                }
                if (requesterId == volunteer.getId()) {
                    throw new BusinessRuleException("You cannot accept your own request.");
                }
                RequestCategory cat = RequestCategory.fromString(categoryStr);
                if (cat.requiresVerifiedVolunteer() && !volunteer.isVerified()) {
                    throw new BusinessRuleException(cat.getDisplayName() + " requires a Coordinator-verified volunteer.");
                }
                try (PreparedStatement up = c.prepareStatement(
                        "UPDATE help_requests SET volunteer_id=?, status='ACCEPTED' WHERE id=? AND status='OPEN'")) {
                    up.setLong(1, volunteer.getId());
                    up.setLong(2, requestId);
                    up.executeUpdate();
                }
                c.commit();
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public boolean confirmCompletion(long requestId, long actorId) throws SQLException {
        try (Connection c = openConn()) {
            c.setAutoCommit(false);
            try {
                long reqId, volId;
                boolean rc, vc;
                String status, title;
                BigDecimal hrs;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT requester_id, volunteer_id, requester_confirmed, volunteer_confirmed, status, duration_hours, title FROM help_requests WHERE id=? FOR UPDATE")) {
                    ps.setLong(1, requestId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new BusinessRuleException("Request not found.");
                        reqId = rs.getLong("requester_id");
                        volId = rs.getLong("volunteer_id");
                        rc = rs.getBoolean("requester_confirmed");
                        vc = rs.getBoolean("volunteer_confirmed");
                        status = rs.getString("status");
                        hrs = rs.getBigDecimal("duration_hours");
                        title = rs.getString("title");
                    }
                }
                if (!"ACCEPTED".equals(status)) {
                    throw new BusinessRuleException("Only accepted requests can be confirmed.");
                }
                if (actorId == reqId) rc = true;
                else if (actorId == volId) vc = true;
                else throw new UnauthorizedException("Only requester or volunteer can confirm.", true);

                try (PreparedStatement up = c.prepareStatement(
                        "UPDATE help_requests SET requester_confirmed=?, volunteer_confirmed=? WHERE id=?")) {
                    up.setBoolean(1, rc);
                    up.setBoolean(2, vc);
                    up.setLong(3, requestId);
                    up.executeUpdate();
                }

                boolean settled = false;
                if (rc && vc) {
                    try (PreparedStatement up = c.prepareStatement("UPDATE help_requests SET status='COMPLETED' WHERE id=?")) {
                        up.setLong(1, requestId);
                        up.executeUpdate();
                    }
                    transferCredits(c, reqId, volId, requestId, hrs, title);
                    settled = true;
                }
                c.commit();
                return settled;
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public void cancelRequest(long requestId, long actorId) throws SQLException {
        try (Connection c = openConn()) {
            c.setAutoCommit(false);
            try {
                long reqId;
                String status, title;
                BigDecimal hrs;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT requester_id, status, duration_hours, title FROM help_requests WHERE id=? FOR UPDATE")) {
                    ps.setLong(1, requestId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new BusinessRuleException("Request not found.");
                        reqId = rs.getLong("requester_id");
                        status = rs.getString("status");
                        hrs = rs.getBigDecimal("duration_hours");
                        title = rs.getString("title");
                    }
                }
                if (reqId != actorId) throw new UnauthorizedException("Only the requester can cancel.", true);
                if (!"OPEN".equals(status) && !"ACCEPTED".equals(status)) {
                    throw new BusinessRuleException("Only open or accepted requests can be cancelled.");
                }
                try (PreparedStatement up = c.prepareStatement("UPDATE help_requests SET status='CANCELLED' WHERE id=?")) {
                    up.setLong(1, requestId);
                    up.executeUpdate();
                }
                refundHeldCredits(c, reqId, requestId, hrs, "Released held credits on cancellation: " + title);
                c.commit();
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public void setMemberVerification(long targetUserId, boolean verified) throws SQLException {
        try (Connection c = openConn();
             PreparedStatement ps = c.prepareStatement("UPDATE users SET verified=? WHERE id=?")) {
            ps.setBoolean(1, verified);
            ps.setLong(2, targetUserId);
            ps.executeUpdate();
        }
    }

    public void grantPoolCredits(long targetUserId, BigDecimal amount, String reason) throws SQLException {
        try (Connection c = openConn()) {
            c.setAutoCommit(false);
            try {
                BigDecimal avail;
                try (PreparedStatement ws = c.prepareStatement("SELECT available_credits FROM wallets WHERE user_id=? FOR UPDATE")) {
                    ws.setLong(1, targetUserId);
                    try (ResultSet rs = ws.executeQuery()) {
                        if (!rs.next()) throw new BusinessRuleException("Wallet not found.");
                        avail = rs.getBigDecimal("available_credits");
                    }
                }
                BigDecimal next = avail.add(amount);
                try (PreparedStatement uw = c.prepareStatement("UPDATE wallets SET available_credits=? WHERE user_id=?")) {
                    uw.setBigDecimal(1, next);
                    uw.setLong(2, targetUserId);
                    uw.executeUpdate();
                }
                try (PreparedStatement tx = c.prepareStatement(
                        "INSERT INTO wallet_transactions (user_id, request_id, tx_type, amount, balance_after, description) VALUES (?,NULL,'POOL_GRANT',?,?,?)")) {
                    tx.setLong(1, targetUserId);
                    tx.setBigDecimal(2, amount);
                    tx.setBigDecimal(3, next);
                    tx.setString(4, reason);
                    tx.executeUpdate();
                }
                c.commit();
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public void submitRating(long requestId, long raterId, int score, String comment) throws SQLException {
        if (score < 1 || score > 5) throw new BusinessRuleException("Rating must be between 1 and 5.");
        try (Connection c = openConn()) {
            long reqId, volId;
            String status;
            try (PreparedStatement ps = c.prepareStatement("SELECT requester_id, volunteer_id, status FROM help_requests WHERE id=?")) {
                ps.setLong(1, requestId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new BusinessRuleException("Request not found.");
                    reqId = rs.getLong("requester_id");
                    volId = rs.getLong("volunteer_id");
                    status = rs.getString("status");
                }
            }
            if (!"COMPLETED".equals(status)) throw new BusinessRuleException("Only completed requests can be rated.");
            long rateeId = (raterId == reqId) ? volId : (raterId == volId ? reqId : -1);
            if (rateeId < 0) throw new UnauthorizedException("Only exchange participants can rate.", true);

            try (PreparedStatement ins = c.prepareStatement("""
                INSERT INTO ratings (request_id, rater_id, ratee_id, score, comment)
                VALUES (?,?,?,?,?) ON DUPLICATE KEY UPDATE score=VALUES(score), comment=VALUES(comment)
                """)) {
                ins.setLong(1, requestId);
                ins.setLong(2, raterId);
                ins.setLong(3, rateeId);
                ins.setInt(4, score);
                ins.setString(5, comment != null ? comment.trim() : "");
                ins.executeUpdate();
            }
        }
    }

    public Map<String, Object> loadDashboardStats() throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        try (Connection c = openConn()) {
            m.put("members", scalarLong(c, "SELECT COUNT(*) FROM users"));
            m.put("verified", scalarLong(c, "SELECT COUNT(*) FROM users WHERE verified = TRUE"));
            m.put("openRequests", scalarLong(c, "SELECT COUNT(*) FROM help_requests WHERE status = 'OPEN'"));
            m.put("completedRequests", scalarLong(c, "SELECT COUNT(*) FROM help_requests WHERE status = 'COMPLETED'"));
            m.put("totalHours", scalarDecimal(c, "SELECT COALESCE(SUM(duration_hours), 0) FROM help_requests WHERE status = 'COMPLETED'"));
            m.put("totalCredits", scalarDecimal(c, "SELECT COALESCE(SUM(available_credits + held_credits), 0) FROM wallets"));
        }
        return m;
    }

    public List<String[]> loadHoursByCategory() throws SQLException {
        return queryStringRows("SELECT category, COUNT(*), COALESCE(SUM(duration_hours), 0) FROM help_requests WHERE status='COMPLETED' GROUP BY category ORDER BY 3 DESC");
    }

    public void exportRequestsCsv(Path destination) throws Exception {
        StringBuilder sb = new StringBuilder("ID,Title,Category,Area,Date,Hours,Status,Requester,Volunteer\n");
        String sql = """
            SELECT hr.id, hr.title, hr.category, hr.area, hr.scheduled_date, hr.duration_hours, hr.status,
                   req.full_name, COALESCE(vol.full_name, 'Unassigned')
            FROM help_requests hr
            JOIN users req ON req.id = hr.requester_id
            LEFT JOIN users vol ON vol.id = hr.volunteer_id
            ORDER BY hr.id
            """;
        try (Connection c = openConn();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                sb.append(rs.getLong(1)).append(',')
                  .append(csv(rs.getString(2))).append(',')
                  .append(csv(rs.getString(3))).append(',')
                  .append(csv(rs.getString(4))).append(',')
                  .append(csv(String.valueOf(rs.getDate(5)))).append(',')
                  .append(rs.getBigDecimal(6)).append(',')
                  .append(csv(rs.getString(7))).append(',')
                  .append(csv(rs.getString(8))).append(',')
                  .append(csv(rs.getString(9))).append('\n');
            }
        }
        Files.writeString(destination, sb.toString(), StandardCharsets.UTF_8);
    }

    private void transferCredits(Connection c, long reqId, long volId, long requestId, BigDecimal hrs, String title) throws SQLException {
        BigDecimal reqAvail, reqHeld;
        try (PreparedStatement ps = c.prepareStatement("SELECT available_credits, held_credits FROM wallets WHERE user_id=? FOR UPDATE")) {
            ps.setLong(1, reqId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); reqAvail = rs.getBigDecimal(1); reqHeld = rs.getBigDecimal(2); }
        }
        BigDecimal amt = reqHeld.min(hrs);
        try (PreparedStatement up = c.prepareStatement("UPDATE wallets SET held_credits=? WHERE user_id=?")) {
            up.setBigDecimal(1, reqHeld.subtract(amt));
            up.setLong(2, reqId);
            up.executeUpdate();
        }
        try (PreparedStatement tx = c.prepareStatement(
                "INSERT INTO wallet_transactions (user_id, request_id, tx_type, amount, balance_after, description) VALUES (?,?,'SPEND',?,?,?)")) {
            tx.setLong(1, reqId); tx.setLong(2, requestId); tx.setBigDecimal(3, amt.negate());
            tx.setBigDecimal(4, reqAvail); tx.setString(5, "Completed request settled: " + title); tx.executeUpdate();
        }

        BigDecimal volAvail;
        try (PreparedStatement ps = c.prepareStatement("SELECT available_credits FROM wallets WHERE user_id=? FOR UPDATE")) {
            ps.setLong(1, volId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); volAvail = rs.getBigDecimal(1); }
        }
        BigDecimal volNext = volAvail.add(amt);
        try (PreparedStatement up = c.prepareStatement("UPDATE wallets SET available_credits=? WHERE user_id=?")) {
            up.setBigDecimal(1, volNext); up.setLong(2, volId); up.executeUpdate();
        }
        try (PreparedStatement tx = c.prepareStatement(
                "INSERT INTO wallet_transactions (user_id, request_id, tx_type, amount, balance_after, description) VALUES (?,?,'EARN',?,?,?)")) {
            tx.setLong(1, volId); tx.setLong(2, requestId); tx.setBigDecimal(3, amt);
            tx.setBigDecimal(4, volNext); tx.setString(5, "Earned time credits for helping: " + title); tx.executeUpdate();
        }
    }

    private void refundHeldCredits(Connection c, long userId, long requestId, BigDecimal hrs, String desc) throws SQLException {
        BigDecimal avail, held;
        try (PreparedStatement ps = c.prepareStatement("SELECT available_credits, held_credits FROM wallets WHERE user_id=? FOR UPDATE")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); avail = rs.getBigDecimal(1); held = rs.getBigDecimal(2); }
        }
        BigDecimal rel = held.min(hrs);
        BigDecimal nextAvail = avail.add(rel);
        try (PreparedStatement up = c.prepareStatement("UPDATE wallets SET available_credits=?, held_credits=? WHERE user_id=?")) {
            up.setBigDecimal(1, nextAvail); up.setBigDecimal(2, held.subtract(rel)); up.setLong(3, userId); up.executeUpdate();
        }
        try (PreparedStatement tx = c.prepareStatement(
                "INSERT INTO wallet_transactions (user_id, request_id, tx_type, amount, balance_after, description) VALUES (?,?,'RELEASE',?,?,?)")) {
            tx.setLong(1, userId); tx.setLong(2, requestId); tx.setBigDecimal(3, rel);
            tx.setBigDecimal(4, nextAvail); tx.setString(5, desc); tx.executeUpdate();
        }
    }

    private List<String[]> queryStringRows(String sql) throws SQLException {
        List<String[]> rows = new ArrayList<>();
        try (Connection c = openConn();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int cols = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                String[] row = new String[cols];
                for (int i = 0; i < cols; i++) row[i] = String.valueOf(rs.getObject(i + 1));
                rows.add(row);
            }
        }
        return rows;
    }

    private long scalarLong(Connection c, String sql) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    private BigDecimal scalarDecimal(Connection c, String sql) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
        }
    }

    private CommunityMember mapMember(ResultSet rs) throws SQLException {
        CommunityMember m = MemberFactory.create(rs.getString("role"));
        m.setId(rs.getLong("id"));
        m.setFullName(rs.getString("full_name"));
        m.setEmail(rs.getString("email"));
        m.setPasswordHash(rs.getString("password_hash"));
        m.setArea(rs.getString("area"));
        m.setBio(rs.getString("bio"));
        m.setVerified(rs.getBoolean("verified"));
        m.setPhone(rs.getString("phone"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) m.setCreatedAt(ts.toInstant());
        m.setAverageRating(rs.getDouble("avg_rating"));
        return m;
    }

    private List<Skill> loadSkills(Connection c, long userId) throws SQLException {
        List<Skill> skills = new ArrayList<>();
        String sql = "SELECT s.id, s.name, s.category, ms.proficiency FROM member_skills ms JOIN skills s ON s.id = ms.skill_id WHERE ms.user_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    skills.add(new Skill(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4)));
                }
            }
        }
        return skills;
    }

    private HelpRequest mapRequest(ResultSet rs) throws SQLException {
        HelpRequest hr = new HelpRequest();
        hr.setId(rs.getLong("id"));
        hr.setRequesterId(rs.getLong("requester_id"));
        hr.setRequesterName(rs.getString("requester_name"));
        hr.setRequesterRole(rs.getString("requester_role"));
        long vol = rs.getLong("volunteer_id");
        hr.setVolunteerId(rs.wasNull() ? null : vol);
        hr.setVolunteerName(rs.getString("volunteer_name"));
        hr.setTitle(rs.getString("title"));
        hr.setDescription(rs.getString("description"));
        hr.setCategory(rs.getString("category"));
        hr.setArea(rs.getString("area"));
        java.sql.Date d = rs.getDate("scheduled_date");
        if (d != null) hr.setScheduledDate(d.toLocalDate());
        hr.setDurationHours(rs.getBigDecimal("duration_hours"));
        hr.setStatus(rs.getString("status"));
        hr.setRequesterConfirmed(rs.getBoolean("requester_confirmed"));
        hr.setVolunteerConfirmed(rs.getBoolean("volunteer_confirmed"));
        hr.setDisputeReason(rs.getString("dispute_reason"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) hr.setCreatedAt(ts.toInstant());
        return hr;
    }

    private String csv(String s) {
        return "\"" + (s == null ? "" : s.replace("\"", "\"\"")) + "\"";
    }
}
