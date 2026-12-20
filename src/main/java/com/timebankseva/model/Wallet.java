package com.timebankseva.model;

import java.math.BigDecimal;
import java.time.Instant;

public class Wallet {
    private Long id;
    private Long userId;
    private BigDecimal availableCredits;
    private BigDecimal heldCredits;
    private Instant updatedAt;

    public Wallet() {
    }

    public Wallet(Long userId, BigDecimal availableCredits, BigDecimal heldCredits) {
        this.userId = userId;
        this.availableCredits = availableCredits;
        this.heldCredits = heldCredits;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public BigDecimal getAvailableCredits() { return availableCredits; }
    public void setAvailableCredits(BigDecimal availableCredits) { this.availableCredits = availableCredits; }
    public BigDecimal getHeldCredits() { return heldCredits; }
    public void setHeldCredits(BigDecimal heldCredits) { this.heldCredits = heldCredits; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
