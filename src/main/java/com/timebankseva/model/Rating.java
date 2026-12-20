package com.timebankseva.model;

import java.time.Instant;

public class Rating {
    private Long id;
    private Long requestId;
    private Long raterId;
    private String raterName;
    private Long rateeId;
    private String rateeName;
    private int score;
    private String comment;
    private Instant createdAt;

    public Rating() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRequestId() { return requestId; }
    public void setRequestId(Long requestId) { this.requestId = requestId; }
    public Long getRaterId() { return raterId; }
    public void setRaterId(Long raterId) { this.raterId = raterId; }
    public String getRaterName() { return raterName; }
    public void setRaterName(String raterName) { this.raterName = raterName; }
    public Long getRateeId() { return rateeId; }
    public void setRateeId(Long rateeId) { this.rateeId = rateeId; }
    public String getRateeName() { return rateeName; }
    public void setRateeName(String rateeName) { this.rateeName = rateeName; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
