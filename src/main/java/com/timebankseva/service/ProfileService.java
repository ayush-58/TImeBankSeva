package com.timebankseva.service;

import com.timebankseva.exception.BusinessRuleException;
import com.timebankseva.model.CommunityMember;
import com.timebankseva.model.RequestCategory;
import com.timebankseva.model.Skill;
import com.timebankseva.repository.SkillRepository;
import com.timebankseva.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProfileService {
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;

    public ProfileService(UserRepository userRepository, SkillRepository skillRepository) {
        this.userRepository = userRepository;
        this.skillRepository = skillRepository;
    }

    public CommunityMember getProfile(Long userId) {
        CommunityMember member = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessRuleException("Member not found"));
        member.setSkills(skillRepository.findSkillsForUser(userId));
        return member;
    }

    public List<CommunityMember> listAllProfiles() {
        List<CommunityMember> members = userRepository.findAll();
        for (CommunityMember m : members) {
            m.setSkills(skillRepository.findSkillsForUser(m.getId()));
        }
        return members;
    }

    public List<Skill> listCatalogSkills() {
        return skillRepository.findAllSkills();
    }

    @Transactional
    public CommunityMember updateProfile(Long userId, String fullName, String area, String bio, String phone) {
        if (fullName == null || fullName.isBlank() || area == null || area.isBlank()) {
            throw new BusinessRuleException("Full name and area are required");
        }
        userRepository.updateProfile(userId, fullName.trim(), area.trim(), bio != null ? bio.trim() : "", phone != null ? phone.trim() : "");
        return getProfile(userId);
    }

    @Transactional
    public List<Skill> addSkill(Long userId, String skillName, String category, String proficiency) {
        if (skillName == null || skillName.isBlank()) {
            throw new BusinessRuleException("Skill name is required");
        }
        RequestCategory validCat = RequestCategory.fromString(category);
        Long skillId = skillRepository.insertSkillIfAbsent(skillName.trim(), validCat.name());
        skillRepository.addMemberSkill(userId, skillId, proficiency != null ? proficiency.toUpperCase() : "INTERMEDIATE");
        return skillRepository.findSkillsForUser(userId);
    }

    @Transactional
    public List<Skill> removeSkill(Long userId, Long skillId) {
        skillRepository.removeMemberSkill(userId, skillId);
        return skillRepository.findSkillsForUser(userId);
    }
}
