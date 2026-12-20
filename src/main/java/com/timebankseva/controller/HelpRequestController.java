package com.timebankseva.controller;

import com.timebankseva.config.AuthInterceptor;
import com.timebankseva.model.HelpRequest;
import com.timebankseva.service.HelpRequestService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/requests")
public class HelpRequestController {
    private final HelpRequestService requestService;

    public HelpRequestController(HelpRequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping
    public List<HelpRequest> search(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String area,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            HttpSession session) {
        Long viewerId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        LocalDate parsedDate = (date != null && !date.isBlank()) ? LocalDate.parse(date) : null;
        return requestService.searchRequests(category, area, parsedDate, keyword, status, viewerId);
    }

    @GetMapping("/mine")
    public List<HelpRequest> mine(HttpSession session) {
        Long userId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        return requestService.getMemberRequests(userId);
    }

    @PostMapping
    public HelpRequest create(@RequestBody Map<String, Object> body, HttpSession session) {
        Long userId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        LocalDate scheduledDate = LocalDate.parse(String.valueOf(body.get("scheduledDate")));
        BigDecimal duration = new BigDecimal(String.valueOf(body.get("durationHours")));
        return requestService.createRequest(
                userId,
                String.valueOf(body.get("title")),
                String.valueOf(body.get("description")),
                String.valueOf(body.get("category")),
                String.valueOf(body.get("area")),
                scheduledDate,
                duration
        );
    }

    @PostMapping("/{id}/accept")
    public HelpRequest accept(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        return requestService.acceptRequest(id, userId);
    }

    @PostMapping("/{id}/confirm")
    public HelpRequest confirm(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        return requestService.confirmCompletion(id, userId);
    }

    @PostMapping("/{id}/cancel")
    public HelpRequest cancel(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        return requestService.cancelRequest(id, userId);
    }

    @PostMapping("/{id}/dispute")
    public HelpRequest dispute(@PathVariable Long id, @RequestBody Map<String, String> body, HttpSession session) {
        Long userId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        return requestService.raiseDispute(id, userId, body.get("reason"));
    }
}
