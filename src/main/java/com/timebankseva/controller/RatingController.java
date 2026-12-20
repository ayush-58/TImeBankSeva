package com.timebankseva.controller;

import com.timebankseva.config.AuthInterceptor;
import com.timebankseva.model.Rating;
import com.timebankseva.service.RatingService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ratings")
public class RatingController {
    private final RatingService ratingService;

    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    @PostMapping
    public Map<String, Object> submit(@RequestBody Map<String, Object> body, HttpSession session) {
        Long userId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        Long requestId = Long.valueOf(String.valueOf(body.get("requestId")));
        int score = Integer.parseInt(String.valueOf(body.get("score")));
        String comment = body.get("comment") != null ? String.valueOf(body.get("comment")) : "";
        ratingService.submitRating(requestId, userId, score, comment);
        return Map.of("message", "Thank you for sharing your rating!");
    }

    @GetMapping("/member/{memberId}")
    public List<Rating> byMember(@PathVariable Long memberId) {
        return ratingService.getRatingsForMember(memberId);
    }
}
