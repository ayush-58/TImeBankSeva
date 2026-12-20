package com.timebankseva.controller;

import com.timebankseva.config.AuthInterceptor;
import com.timebankseva.service.ReportService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary() {
        return Map.of(
                "hoursByCategory", reportService.getHoursByCategory(),
                "hoursByArea", reportService.getHoursByArea(),
                "volunteerContributions", reportService.getVolunteerContributions()
        );
    }

    @GetMapping(value = "/export.csv", produces = "text/csv")
    public ResponseEntity<String> exportCsv() {
        String csv = reportService.exportRequestsCsv();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"timebank-seva-requests.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }

    @GetMapping(value = "/certificate", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> myCertificate(HttpSession session) {
        Long userId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        return ResponseEntity.ok(reportService.generateStudentCertificateHtml(userId));
    }

    @GetMapping(value = "/certificate/{userId}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> certificateForUser(@PathVariable Long userId) {
        return ResponseEntity.ok(reportService.generateStudentCertificateHtml(userId));
    }
}
