package com.timebankseva.service;

import com.timebankseva.exception.BusinessRuleException;
import com.timebankseva.exception.UnauthorizedException;
import com.timebankseva.model.CommunityMember;
import com.timebankseva.model.MemberFactory;
import com.timebankseva.model.Role;
import com.timebankseva.repository.SkillRepository;
import com.timebankseva.repository.UserRepository;
import com.timebankseva.util.BackgroundAuditLogger;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final WalletService walletService;
    private final BCryptPasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository,
                       SkillRepository skillRepository,
                       WalletService walletService,
                       BCryptPasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.skillRepository = skillRepository;
        this.walletService = walletService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public CommunityMember register(String fullName, String email, String password, String roleStr, String area, String bio, String phone) {
        if (fullName == null || fullName.isBlank()) {
            throw new BusinessRuleException("Full name is required");
        }
        if (email == null || !email.contains("@")) {
            throw new BusinessRuleException("Valid email address is required");
        }
        if (password == null || password.length() < 6) {
            throw new BusinessRuleException("Password must be at least 6 characters");
        }
        if (area == null || area.isBlank()) {
            throw new BusinessRuleException("Neighbourhood area is required");
        }
        if (userRepository.findByEmail(email.trim()).isPresent()) {
            throw new BusinessRuleException("An account with this email already exists");
        }

        Role role = Role.fromString(roleStr);
        if (role == Role.COORDINATOR) {
            throw new BusinessRuleException("Coordinator accounts cannot be self-registered; please sign in as a Student or Senior");
        }

        CommunityMember member = MemberFactory.create(role);
        member.setFullName(fullName.trim());
        member.setEmail(email.trim().toLowerCase());
        member.setPasswordHash(passwordEncoder.encode(password));
        member.setArea(area.trim());
        member.setBio(bio != null ? bio.trim() : "");
        member.setPhone(phone != null ? phone.trim() : "");
        member.setVerified(role == Role.SENIOR); // Seniors are auto-verified; student volunteers are verified by coordinator

        Long id = userRepository.insert(member);
        walletService.initializeWelcomeWallet(id);
        BackgroundAuditLogger.getInstance().logEvent(member.getEmail(), "REGISTER", "role=" + role + ", area=" + member.getArea());
        return getMemberWithSkills(id);
    }

    public CommunityMember login(String email, String password) {
        if (email == null || password == null) {
            throw new UnauthorizedException("Email and password are required");
        }
        CommunityMember member = userRepository.findByEmail(email.trim())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(password, member.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        member.setSkills(skillRepository.findSkillsForUser(member.getId()));
        BackgroundAuditLogger.getInstance().logEvent(member.getEmail(), "LOGIN", "role=" + member.getRole());
        return member;
    }

    public CommunityMember getMemberWithSkills(Long userId) {
        CommunityMember member = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Session user not found"));
        member.setSkills(skillRepository.findSkillsForUser(userId));
        return member;
    }
}
