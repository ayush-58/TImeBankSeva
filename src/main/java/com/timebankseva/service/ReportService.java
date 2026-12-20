package com.timebankseva.service;

import com.timebankseva.exception.BusinessRuleException;
import com.timebankseva.model.CommunityMember;
import com.timebankseva.repository.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {
    private final JdbcTemplate jdbc;
    private final UserRepository userRepository;

    public ReportService(JdbcTemplate jdbc, UserRepository userRepository) {
        this.jdbc = jdbc;
        this.userRepository = userRepository;
    }

    public List<Map<String, Object>> getHoursByCategory() {
        return jdbc.queryForList("""
            SELECT category,
                   COUNT(*) AS completed_count,
                   COALESCE(SUM(duration_hours), 0) AS total_hours
            FROM help_requests
            WHERE status = 'COMPLETED'
            GROUP BY category
            ORDER BY total_hours DESC
            """);
    }

    public List<Map<String, Object>> getHoursByArea() {
        return jdbc.queryForList("""
            SELECT area,
                   COUNT(*) AS completed_count,
                   COALESCE(SUM(duration_hours), 0) AS total_hours
            FROM help_requests
            WHERE status = 'COMPLETED'
            GROUP BY area
            ORDER BY total_hours DESC
            """);
    }

    public List<Map<String, Object>> getVolunteerContributions() {
        return jdbc.queryForList("""
            SELECT u.id,
                   u.full_name,
                   u.role,
                   u.area,
                   u.verified,
                   COUNT(hr.id) AS completed_sessions,
                   COALESCE(SUM(hr.duration_hours), 0) AS total_hours,
                   COALESCE((SELECT AVG(r.score) FROM ratings r WHERE r.ratee_id = u.id), 0) AS avg_rating
            FROM users u
            LEFT JOIN help_requests hr ON hr.volunteer_id = u.id AND hr.status = 'COMPLETED'
            WHERE u.role IN ('STUDENT', 'SENIOR')
            GROUP BY u.id, u.full_name, u.role, u.area, u.verified
            ORDER BY total_hours DESC, completed_sessions DESC
            """);
    }

    public String exportRequestsCsv() {
        List<Map<String, Object>> rows = jdbc.queryForList("""
            SELECT hr.id, hr.title, hr.category, hr.area, hr.scheduled_date,
                   hr.duration_hours, hr.status,
                   req.full_name AS requester, COALESCE(vol.full_name, 'Unassigned') AS volunteer
            FROM help_requests hr
            JOIN users req ON req.id = hr.requester_id
            LEFT JOIN users vol ON vol.id = hr.volunteer_id
            ORDER BY hr.id ASC
            """);

        StringBuilder sb = new StringBuilder();
        sb.append("ID,Title,Category,Area,ScheduledDate,DurationHours,Status,Requester,Volunteer\n");
        for (Map<String, Object> row : rows) {
            sb.append(row.get("id")).append(',')
              .append(csvEscape(row.get("title"))).append(',')
              .append(csvEscape(row.get("category"))).append(',')
              .append(csvEscape(row.get("area"))).append(',')
              .append(csvEscape(row.get("scheduled_date"))).append(',')
              .append(row.get("duration_hours")).append(',')
              .append(csvEscape(row.get("status"))).append(',')
              .append(csvEscape(row.get("requester"))).append(',')
              .append(csvEscape(row.get("volunteer"))).append('\n');
        }
        return sb.toString();
    }

    public String generateStudentCertificateHtml(Long userId) {
        CommunityMember member = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessRuleException("Member not found"));

        Map<String, Object> summary = jdbc.queryForMap("""
            SELECT COUNT(*) AS sessions,
                   COALESCE(SUM(duration_hours), 0) AS total_hours
            FROM help_requests
            WHERE volunteer_id = ? AND status = 'COMPLETED'
            """, userId);

        long sessions = ((Number) summary.get("sessions")).longValue();
        BigDecimal totalHours = (BigDecimal) summary.get("total_hours");

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <title>TimeBank Seva - Volunteer Hours Certificate</title>
              <style>
                body { font-family: Georgia, serif; background: #FAF6EE; color: #1E3A34; padding: 40px; }
                .cert { max-width: 780px; margin: 0 auto; background: #FFFDF8; border: 8px double #1E5649; padding: 48px; text-align: center; box-shadow: 0 12px 32px rgba(30,58,52,0.1); }
                .eyebrow { letter-spacing: 3px; text-transform: uppercase; color: #B86B1B; font-size: 13px; font-family: sans-serif; }
                h1 { font-size: 36px; margin: 12px 0 8px; color: #164037; }
                .subtitle { font-style: italic; color: #4A635D; margin-bottom: 28px; }
                .name { font-size: 30px; color: #1E5649; border-bottom: 2px solid #D9A441; display: inline-block; padding: 6px 24px; margin: 12px 0; }
                .stats { margin: 24px auto; padding: 16px; background: #F2ECE0; border-radius: 8px; max-width: 480px; font-family: sans-serif; }
                .footer { margin-top: 40px; display: flex; justify-content: space-between; font-family: sans-serif; font-size: 13px; color: #526A63; }
                @media print { .no-print { display: none; } body { background: #fff; padding: 0; } }
              </style>
            </head>
            <body>
              <div class="cert">
                <div class="eyebrow">TimeBank Seva • Community Service Record</div>
                <h1>Certificate of Intergenerational Service</h1>
                <p class="subtitle">"Let's make time for each other."</p>
                <p>This certifies that</p>
                <div class="name">%s</div>
                <p>Role: <strong>%s</strong> &bull; Neighbourhood: <strong>%s</strong></p>
                <div class="stats">
                  <strong>%s Verified Time Credits (Hours)</strong><br/>
                  across <strong>%d Completed Community Help Sessions</strong>
                </div>
                <p>Awarded in recognition of compassionate neighbourhood service where every hour has equal value.</p>
                <div class="footer">
                  <span>Issued on: %s</span>
                  <span>Verified by TimeBank Seva Coordinator</span>
                </div>
                <p class="no-print" style="margin-top:24px;">
                  <button onclick="window.print()" style="padding:10px 20px;background:#1E5649;color:#fff;border:none;border-radius:6px;cursor:pointer;">Print / Save as PDF</button>
                </p>
              </div>
            </body>
            </html>
            """.formatted(
                escapeHtml(member.getFullName()),
                escapeHtml(member.getRoleBadge()),
                escapeHtml(member.getArea()),
                totalHours.toPlainString(),
                sessions,
                LocalDate.now().toString()
        );
    }

    private String csvEscape(Object val) {
        if (val == null) return "";
        String s = val.toString().replace("\"", "\"\"");
        return "\"" + s + "\"";
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
