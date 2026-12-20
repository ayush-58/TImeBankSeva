package com.timebankseva.service;

import com.timebankseva.model.CommunityMember;
import com.timebankseva.model.HelpRequest;
import com.timebankseva.model.Skill;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class DefaultMatchScoringStrategy implements MatchScoringStrategy {

    @Override
    public int scoreMatch(CommunityMember volunteer, HelpRequest request, LocalDate preferredDate) {
        if (volunteer == null || request == null) {
            return 0;
        }
        int score = 20; // base relevance

        // Area match (+35)
        if (volunteer.getArea() != null && request.getArea() != null
                && volunteer.getArea().equalsIgnoreCase(request.getArea())) {
            score += 35;
        }

        // Skill/category match (+35)
        boolean skillCategoryMatch = volunteer.getSkills().stream()
                .map(Skill::getCategory)
                .anyMatch(cat -> cat != null && cat.equalsIgnoreCase(request.getCategory()));
        if (skillCategoryMatch) {
            score += 35;
        }

        // Date proximity (+10)
        if (preferredDate != null && request.getScheduledDate() != null
                && preferredDate.equals(request.getScheduledDate())) {
            score += 10;
        } else if (request.getScheduledDate() != null && !request.getScheduledDate().isBefore(LocalDate.now())) {
            score += 5;
        }

        return Math.min(100, score);
    }

    @Override
    public String explainMatch(CommunityMember volunteer, HelpRequest request, LocalDate preferredDate) {
        if (volunteer == null || request == null) {
            return "Open community request";
        }
        List<String> reasons = new ArrayList<>();
        if (volunteer.getArea() != null && volunteer.getArea().equalsIgnoreCase(request.getArea())) {
            reasons.add("Same neighbourhood (" + request.getArea() + ")");
        }
        boolean skillMatch = volunteer.getSkills().stream()
                .anyMatch(s -> s.getCategory() != null && s.getCategory().equalsIgnoreCase(request.getCategory()));
        if (skillMatch) {
            reasons.add("Matches your skill");
        }
        if (preferredDate != null && preferredDate.equals(request.getScheduledDate())) {
            reasons.add("Exact date match");
        }
        return reasons.isEmpty() ? "Community opportunity" : String.join(" • ", reasons);
    }
}
