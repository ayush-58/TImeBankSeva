package com.timebankseva.service;

import com.timebankseva.exception.BusinessRuleException;
import com.timebankseva.model.CommunityMember;
import com.timebankseva.model.HelpRequest;
import com.timebankseva.model.RequestStatus;
import com.timebankseva.repository.HelpRequestRepository;
import com.timebankseva.repository.RatingRepository;
import com.timebankseva.repository.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CoordinatorService {
    private final UserRepository userRepository;
    private final HelpRequestRepository requestRepository;
    private final RatingRepository ratingRepository;
    private final WalletService walletService;
    private final JdbcTemplate jdbc;

    public CoordinatorService(UserRepository userRepository,
                              HelpRequestRepository requestRepository,
                              RatingRepository ratingRepository,
                              WalletService walletService,
                              JdbcTemplate jdbc) {
        this.userRepository = userRepository;
        this.requestRepository = requestRepository;
        this.ratingRepository = ratingRepository;
        this.walletService = walletService;
        this.jdbc = jdbc;
    }

    public List<CommunityMember> getAllMembers() {
        return userRepository.findAll();
    }

    @Transactional
    public CommunityMember setMemberVerification(Long targetUserId, boolean verified) {
        CommunityMember member = userRepository.findById(targetUserId)
                .orElseThrow(() -> new BusinessRuleException("Member not found"));
        userRepository.updateVerified(targetUserId, verified);
        member.setVerified(verified);
        return member;
    }

    public List<HelpRequest> getDisputedRequests() {
        return requestRepository.findFiltered(null, null, null, null, RequestStatus.DISPUTED.name());
    }

    @Transactional
    public HelpRequest resolveDispute(Long requestId, String outcome, String note) {
        HelpRequest hr = requestRepository.findById(requestId)
                .orElseThrow(() -> new BusinessRuleException("Help request not found"));
        if (!RequestStatus.DISPUTED.name().equals(hr.getStatus())) {
            throw new BusinessRuleException("Request is not currently disputed");
        }

        if ("REFUND_REQUESTER".equalsIgnoreCase(outcome)) {
            requestRepository.resolveDispute(requestId, RequestStatus.CANCELLED.name(), "Resolved by coordinator (refunded): " + note);
            walletService.releaseHeldCredits(hr.getRequesterId(), hr.getId(), hr.getDurationHours(),
                    "Dispute resolved - credits refunded to requester");
        } else if ("PAY_VOLUNTEER".equalsIgnoreCase(outcome)) {
            if (hr.getVolunteerId() == null) {
                throw new BusinessRuleException("Cannot pay volunteer because none is assigned");
            }
            requestRepository.resolveDispute(requestId, RequestStatus.COMPLETED.name(), "Resolved by coordinator (settled): " + note);
            walletService.transferHeldCredits(hr.getRequesterId(), hr.getVolunteerId(), hr.getId(), hr.getDurationHours(), hr.getTitle());
        } else {
            throw new BusinessRuleException("Outcome must be REFUND_REQUESTER or PAY_VOLUNTEER");
        }
        return requestRepository.findById(requestId).orElseThrow();
    }

    @Transactional
    public void grantCommunityPoolCredits(Long targetUserId, BigDecimal amount, String reason) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Grant amount must be positive");
        }
        String desc = (reason != null && !reason.isBlank()) ? reason.trim() : "Community Pool support grant";
        walletService.creditAccount(targetUserId, amount, desc);
    }

    public Map<String, Object> getAdminStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalMembers", userRepository.countAll());
        stats.put("verifiedMembers", jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE verified = TRUE", Long.class));
        stats.put("totalRequests", requestRepository.countAll());
        stats.put("openRequests", jdbc.queryForObject("SELECT COUNT(*) FROM help_requests WHERE status = 'OPEN'", Long.class));
        stats.put("completedRequests", jdbc.queryForObject("SELECT COUNT(*) FROM help_requests WHERE status = 'COMPLETED'", Long.class));
        stats.put("disputedRequests", jdbc.queryForObject("SELECT COUNT(*) FROM help_requests WHERE status = 'DISPUTED'", Long.class));
        stats.put("totalHoursExchanged", jdbc.queryForObject("SELECT COALESCE(SUM(duration_hours), 0) FROM help_requests WHERE status = 'COMPLETED'", BigDecimal.class));
        stats.put("totalCreditsInCirculation", jdbc.queryForObject("SELECT COALESCE(SUM(available_credits + held_credits), 0) FROM wallets", BigDecimal.class));
        stats.put("totalRatings", ratingRepository.countAll());
        return stats;
    }
}
