package com.timebankseva.controller;

import com.timebankseva.config.AuthInterceptor;
import com.timebankseva.model.CommunityMember;
import com.timebankseva.model.Skill;
import com.timebankseva.service.ProfileService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/profiles")
public class ProfileController {
    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public List<Map<String, Object>> listAll() {
        return profileService.listAllProfiles().stream()
                .map(AuthController::toSafeMemberDto)
                .toList();
    }

    @GetMapping("/{id}")
    public Map<String, Object> getById(@PathVariable Long id) {
        return AuthController.toSafeMemberDto(profileService.getProfile(id));
    }

    @PutMapping("/me")
    public Map<String, Object> updateMe(@RequestBody Map<String, String> body, HttpSession session) {
        Long userId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        CommunityMember updated = profileService.updateProfile(
                userId, body.get("fullName"), body.get("area"), body.get("bio"), body.get("phone")
        );
        return AuthController.toSafeMemberDto(updated);
    }

    @GetMapping("/skills-catalog")
    public List<Skill> listCatalog() {
        return profileService.listCatalogSkills();
    }

    @PostMapping("/me/skills")
    public List<Skill> addSkill(@RequestBody Map<String, String> body, HttpSession session) {
        Long userId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        return profileService.addSkill(userId, body.get("name"), body.get("category"), body.get("proficiency"));
    }

    @DeleteMapping("/me/skills/{skillId}")
    public ResponseEntity<List<Skill>> removeSkill(@PathVariable Long skillId, HttpSession session) {
        Long userId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        return ResponseEntity.ok(profileService.removeSkill(userId, skillId));
    }
}
