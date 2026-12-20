package com.timebankseva.service;

import com.timebankseva.exception.BusinessRuleException;
import com.timebankseva.exception.UnauthorizedException;
import com.timebankseva.model.CommunityMember;
import com.timebankseva.model.HelpRequest;
import com.timebankseva.model.RequestCategory;
import com.timebankseva.model.RequestStatus;
import com.timebankseva.repository.HelpRequestRepository;
import com.timebankseva.util.BackgroundAuditLogger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
public class HelpRequestService {
    private static final BigDecimal MIN_DURATION = new BigDecimal("0.50");

    private final HelpRequestRepository requestRepository;
    private final WalletService walletService;
    private final ProfileService profileService;
    private final MatchScoringStrategy matchScoringStrategy;

    public HelpRequestService(HelpRequestRepository requestRepository,
                              WalletService walletService,
                              ProfileService profileService,
                              MatchScoringStrategy matchScoringStrategy) {
        this.requestRepository = requestRepository;
        this.walletService = walletService;
        this.profileService = profileService;
        this.matchScoringStrategy = matchScoringStrategy;
    }

    @Transactional
    public HelpRequest createRequest(Long requesterId, String title, String description,
                                     String categoryStr, String area, LocalDate scheduledDate, BigDecimal durationHours) {
        if (title == null || title.isBlank()) {
            throw new BusinessRuleException("Request title is required");
        }
        if (description == null || description.isBlank()) {
            throw new BusinessRuleException("Request description is required");
        }
        if (area == null || area.isBlank()) {
            throw new BusinessRuleException("Area is required");
        }
        if (scheduledDate == null) {
            throw new BusinessRuleException("Scheduled date is required");
        }

        RequestCategory category = RequestCategory.fromString(categoryStr);
        validateDuration(category, durationHours);

        HelpRequest hr = new HelpRequest();
        hr.setRequesterId(requesterId);
        hr.setTitle(title.trim());
        hr.setDescription(description.trim());
        hr.setCategory(category.name());
        hr.setArea(area.trim());
        hr.setScheduledDate(scheduledDate);
        hr.setDurationHours(durationHours);

        Long id = requestRepository.insert(hr);
        walletService.holdCredits(requesterId, id, durationHours, hr.getTitle());
        BackgroundAuditLogger.getInstance().logEvent("user#" + requesterId, "CREATE_REQUEST", "request#" + id + " (" + durationHours + " hrs)");

        return requestRepository.findById(id)
                .orElseThrow(() -> new BusinessRuleException("Failed to load created request"));
    }

    private void validateDuration(RequestCategory category, BigDecimal durationHours) {
        if (durationHours == null) {
            throw new BusinessRuleException("Duration in hours is required");
        }
        if (durationHours.compareTo(MIN_DURATION) < 0) {
            throw new BusinessRuleException("Minimum request duration is 0.5 hours");
        }
        BigDecimal max = BigDecimal.valueOf(category.getMaxDurationHours());
        if (durationHours.compareTo(max) > 0) {
            if (category == RequestCategory.DIGITAL_HELP) {
                throw new BusinessRuleException("Digital Help requests cannot exceed 2.0 hours");
            }
            throw new BusinessRuleException("Maximum request duration is 4.0 hours");
        }
    }

    // Method overloading: quick search by category and area
    public List<HelpRequest> searchRequests(String category, String area) {
        return searchRequests(category, area, null, null, null, null);
    }

    // Method overloading: full search with matching score for the current member
    public List<HelpRequest> searchRequests(String category, String area, LocalDate date,
                                            String keyword, String status, Long viewerUserId) {
        List<HelpRequest> results = requestRepository.findFiltered(category, area, date, keyword, status);
        CommunityMember viewer = viewerUserId != null ? profileService.getProfile(viewerUserId) : null;

        for (HelpRequest hr : results) {
            int score = matchScoringStrategy.scoreMatch(viewer, hr, date);
            hr.setMatchScore(score);
            hr.setMatchReason(matchScoringStrategy.explainMatch(viewer, hr, date));
        }

        if (viewer != null) {
            results.sort(Comparator.comparingInt(HelpRequest::getMatchScore).reversed());
        }
        return results;
    }

    public List<HelpRequest> getMemberRequests(Long userId) {
        return requestRepository.findByMember(userId);
    }

    @Transactional
    public HelpRequest acceptRequest(Long requestId, Long volunteerId) {
        HelpRequest hr = requestRepository.findById(requestId)
                .orElseThrow(() -> new BusinessRuleException("Help request not found"));

        if (!RequestStatus.OPEN.name().equals(hr.getStatus()) || hr.getVolunteerId() != null) {
            throw new BusinessRuleException("This request has already been accepted or is no longer open");
        }
        if (hr.getRequesterId().equals(volunteerId)) {
            throw new BusinessRuleException("You cannot accept your own help request");
        }

        CommunityMember volunteer = profileService.getProfile(volunteerId);
        RequestCategory category = RequestCategory.fromString(hr.getCategory());
        if (category.requiresVerifiedVolunteer() && !volunteer.isVerified()) {
            throw new BusinessRuleException(
                    category.getDisplayName() + " requests require a Coordinator-verified volunteer. Ask your Coordinator to verify your profile."
            );
        }

        int updated = requestRepository.acceptRequest(requestId, volunteerId);
        if (updated == 0) {
            throw new BusinessRuleException("Another volunteer just accepted this request");
        }
        return requestRepository.findById(requestId).orElseThrow();
    }

    @Transactional
    public HelpRequest confirmCompletion(Long requestId, Long actorId) {
        HelpRequest hr = requestRepository.findById(requestId)
                .orElseThrow(() -> new BusinessRuleException("Help request not found"));

        if (!RequestStatus.ACCEPTED.name().equals(hr.getStatus())) {
            throw new BusinessRuleException("Only accepted requests can be confirmed for completion");
        }

        boolean isRequester = hr.getRequesterId().equals(actorId);
        boolean isVolunteer = hr.getVolunteerId() != null && hr.getVolunteerId().equals(actorId);
        if (!isRequester && !isVolunteer) {
            throw new UnauthorizedException("Only the requester or assigned volunteer can confirm completion", true);
        }

        if (isRequester && !hr.isRequesterConfirmed()) {
            requestRepository.markRequesterConfirmed(requestId);
            hr.setRequesterConfirmed(true);
        }
        if (isVolunteer && !hr.isVolunteerConfirmed()) {
            requestRepository.markVolunteerConfirmed(requestId);
            hr.setVolunteerConfirmed(true);
        }

        if (hr.isRequesterConfirmed() && hr.isVolunteerConfirmed()) {
            requestRepository.updateStatus(requestId, RequestStatus.COMPLETED.name());
            walletService.transferHeldCredits(
                    hr.getRequesterId(), hr.getVolunteerId(), hr.getId(), hr.getDurationHours(), hr.getTitle()
            );
            BackgroundAuditLogger.getInstance().logEvent("request#" + requestId, "COMPLETED_TRANSFER", hr.getDurationHours() + " hrs settled");
        }
        return requestRepository.findById(requestId).orElseThrow();
    }

    @Transactional
    public HelpRequest cancelRequest(Long requestId, Long actorId) {
        HelpRequest hr = requestRepository.findById(requestId)
                .orElseThrow(() -> new BusinessRuleException("Help request not found"));

        if (!hr.getRequesterId().equals(actorId)) {
            throw new UnauthorizedException("Only the requester can cancel this request", true);
        }
        if (!RequestStatus.OPEN.name().equals(hr.getStatus()) && !RequestStatus.ACCEPTED.name().equals(hr.getStatus())) {
            throw new BusinessRuleException("Only open or accepted requests can be cancelled");
        }

        requestRepository.updateStatus(requestId, RequestStatus.CANCELLED.name());
        walletService.releaseHeldCredits(
                hr.getRequesterId(), hr.getId(), hr.getDurationHours(),
                "Released held credits on cancellation: " + hr.getTitle()
        );
        return requestRepository.findById(requestId).orElseThrow();
    }

    @Transactional
    public HelpRequest raiseDispute(Long requestId, Long actorId, String reason) {
        HelpRequest hr = requestRepository.findById(requestId)
                .orElseThrow(() -> new BusinessRuleException("Help request not found"));

        boolean isParty = hr.getRequesterId().equals(actorId)
                || (hr.getVolunteerId() != null && hr.getVolunteerId().equals(actorId));
        if (!isParty) {
            throw new UnauthorizedException("Only involved members can raise a dispute", true);
        }
        if (!RequestStatus.ACCEPTED.name().equals(hr.getStatus())) {
            throw new BusinessRuleException("Disputes can only be raised on accepted requests");
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessRuleException("Please provide a brief reason for the dispute");
        }

        requestRepository.markDisputed(requestId, reason.trim());
        return requestRepository.findById(requestId).orElseThrow();
    }
}
