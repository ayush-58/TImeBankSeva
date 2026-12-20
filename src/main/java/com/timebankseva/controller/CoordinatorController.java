package com.timebankseva.controller;

import com.timebankseva.model.HelpRequest;
import com.timebankseva.service.CoordinatorService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/coordinator")
public class CoordinatorController {
    private final CoordinatorService coordinatorService;

    public CoordinatorController(CoordinatorService coordinatorService) {
        this.coordinatorService = coordinatorService;
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        List<Map<String, Object>> members = coordinatorService.getAllMembers().stream()
                .map(AuthController::toSafeMemberDto)
                .toList();
        return Map.of(
                "stats", coordinatorService.getAdminStats(),
                "members", members,
                "disputes", coordinatorService.getDisputedRequests()
        );
    }

    @PostMapping("/verify/{userId}")
    public Map<String, Object> verify(@PathVariable Long userId, @RequestBody Map<String, Boolean> body) {
        boolean verified = Boolean.TRUE.equals(body.get("verified"));
        return AuthController.toSafeMemberDto(coordinatorService.setMemberVerification(userId, verified));
    }

    @PostMapping("/disputes/{requestId}/resolve")
    public HelpRequest resolveDispute(@PathVariable Long requestId, @RequestBody Map<String, String> body) {
        return coordinatorService.resolveDispute(requestId, body.get("outcome"), body.get("note"));
    }

    @PostMapping("/pool/grant")
    public Map<String, Object> grantCredits(@RequestBody Map<String, Object> body) {
        Long userId = Long.valueOf(String.valueOf(body.get("userId")));
        BigDecimal amount = new BigDecimal(String.valueOf(body.get("amount")));
        String reason = body.get("reason") != null ? String.valueOf(body.get("reason")) : "Community Pool Grant";
        coordinatorService.grantCommunityPoolCredits(userId, amount, reason);
        return Map.of("message", "Community credits granted successfully");
    }
}
