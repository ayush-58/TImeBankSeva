package com.timebankseva.controller;

import com.timebankseva.config.AuthInterceptor;
import com.timebankseva.model.CommunityMember;
import com.timebankseva.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, String> body, HttpServletRequest req) {
        CommunityMember member = authService.register(
                body.get("fullName"),
                body.get("email"),
                body.get("password"),
                body.get("role"),
                body.get("area"),
                body.get("bio"),
                body.get("phone")
        );
        establishSession(req, member);
        return ResponseEntity.ok(toSafeMemberDto(member));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> body, HttpServletRequest req) {
        CommunityMember member = authService.login(body.get("email"), body.get("password"));
        establishSession(req, member);
        return ResponseEntity.ok(toSafeMemberDto(member));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.ok(Map.of("message", "Signed out successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute(AuthInterceptor.SESSION_USER_ID) == null) {
            return ResponseEntity.ok(Map.of("authenticated", false));
        }
        Long userId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        CommunityMember member = authService.getMemberWithSkills(userId);
        Map<String, Object> dto = toSafeMemberDto(member);
        dto.put("authenticated", true);
        return ResponseEntity.ok(dto);
    }

    private void establishSession(HttpServletRequest req, CommunityMember member) {
        HttpSession session = req.getSession(true);
        session.setAttribute(AuthInterceptor.SESSION_USER_ID, member.getId());
        session.setAttribute(AuthInterceptor.SESSION_USER_ROLE, member.getRole().name());
    }

    public static Map<String, Object> toSafeMemberDto(CommunityMember m) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", m.getId());
        dto.put("fullName", m.getFullName());
        dto.put("email", m.getEmail());
        dto.put("role", m.getRole().name());
        dto.put("roleBadge", m.getRoleBadge());
        dto.put("permissionsSummary", m.getPermissionsSummary());
        dto.put("area", m.getArea());
        dto.put("bio", m.getBio());
        dto.put("verified", m.isVerified());
        dto.put("phone", m.getPhone());
        dto.put("averageRating", Math.round(m.getAverageRating() * 10.0) / 10.0);
        dto.put("skills", m.getSkills());
        dto.put("canVerifyMembers", m.canVerifyMembers());
        dto.put("canManageCommunityPool", m.canManageCommunityPool());
        return dto;
    }
}
