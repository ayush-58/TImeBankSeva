package com.timebankseva.service;

import com.timebankseva.model.CommunityMember;
import com.timebankseva.model.HelpRequest;

import java.time.LocalDate;

/**
 * Strategy interface for scoring how well a help request matches a volunteer.
 */
public interface MatchScoringStrategy {
    int scoreMatch(CommunityMember volunteer, HelpRequest request, LocalDate preferredDate);

    String explainMatch(CommunityMember volunteer, HelpRequest request, LocalDate preferredDate);
}
