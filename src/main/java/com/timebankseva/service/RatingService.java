package com.timebankseva.service;

import com.timebankseva.exception.BusinessRuleException;
import com.timebankseva.exception.UnauthorizedException;
import com.timebankseva.model.HelpRequest;
import com.timebankseva.model.Rating;
import com.timebankseva.model.RequestStatus;
import com.timebankseva.repository.HelpRequestRepository;
import com.timebankseva.repository.RatingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RatingService {
    private final RatingRepository ratingRepository;
    private final HelpRequestRepository requestRepository;

    public RatingService(RatingRepository ratingRepository, HelpRequestRepository requestRepository) {
        this.ratingRepository = ratingRepository;
        this.requestRepository = requestRepository;
    }

    @Transactional
    public void submitRating(Long requestId, Long raterId, int score, String comment) {
        if (score < 1 || score > 5) {
            throw new BusinessRuleException("Rating score must be between 1 and 5");
        }
        HelpRequest hr = requestRepository.findById(requestId)
                .orElseThrow(() -> new BusinessRuleException("Help request not found"));

        if (!RequestStatus.COMPLETED.name().equals(hr.getStatus())) {
            throw new BusinessRuleException("You can only rate completed help exchanges");
        }
        if (hr.getVolunteerId() == null) {
            throw new BusinessRuleException("Request has no assigned volunteer");
        }

        Long rateeId;
        if (hr.getRequesterId().equals(raterId)) {
            rateeId = hr.getVolunteerId();
        } else if (hr.getVolunteerId().equals(raterId)) {
            rateeId = hr.getRequesterId();
        } else {
            throw new UnauthorizedException("Only participants of this exchange can rate each other", true);
        }

        ratingRepository.insertOrUpdate(requestId, raterId, rateeId, score, comment);
    }

    public List<Rating> getRatingsForMember(Long memberId) {
        return ratingRepository.findByRateeId(memberId);
    }
}
