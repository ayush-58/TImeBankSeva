package com.timebankseva.service;

import com.timebankseva.exception.BusinessRuleException;
import com.timebankseva.model.Wallet;
import com.timebankseva.model.WalletTransaction;
import com.timebankseva.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class WalletService {
    public static final BigDecimal WELCOME_CREDITS = new BigDecimal("2.00");

    private final WalletRepository walletRepository;

    public WalletService(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    public Wallet getWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessRuleException("Wallet not found for member #" + userId));
    }

    public List<WalletTransaction> getTransactions(Long userId) {
        return walletRepository.findTransactionsByUserId(userId);
    }

    @Transactional
    public void initializeWelcomeWallet(Long userId) {
        if (walletRepository.findByUserId(userId).isPresent()) {
            return;
        }
        walletRepository.createWallet(userId, WELCOME_CREDITS);
        walletRepository.insertTransaction(
                userId, null, "WELCOME_BONUS", WELCOME_CREDITS, WELCOME_CREDITS,
                "Welcome time credits on joining TimeBank Seva"
        );
    }

    @Transactional
    public void holdCredits(Long requesterId, Long requestId, BigDecimal amount, String requestTitle) {
        Wallet wallet = getWallet(requesterId);
        if (wallet.getAvailableCredits().compareTo(amount) < 0) {
            throw new BusinessRuleException(
                    "Insufficient available time credits. Required: " + amount + ", Available: " + wallet.getAvailableCredits()
            );
        }
        BigDecimal newAvailable = wallet.getAvailableCredits().subtract(amount);
        BigDecimal newHeld = wallet.getHeldCredits().add(amount);
        walletRepository.updateBalances(requesterId, newAvailable, newHeld);
        walletRepository.insertTransaction(
                requesterId, requestId, "HOLD", amount.negate(), newAvailable,
                "Credits held for request: " + requestTitle
        );
    }

    @Transactional
    public void releaseHeldCredits(Long requesterId, Long requestId, BigDecimal amount, String reason) {
        Wallet wallet = getWallet(requesterId);
        BigDecimal releasable = wallet.getHeldCredits().min(amount);
        BigDecimal newAvailable = wallet.getAvailableCredits().add(releasable);
        BigDecimal newHeld = wallet.getHeldCredits().subtract(releasable);
        walletRepository.updateBalances(requesterId, newAvailable, newHeld);
        walletRepository.insertTransaction(
                requesterId, requestId, "RELEASE", releasable, newAvailable, reason
        );
    }

    @Transactional
    public void transferHeldCredits(Long requesterId, Long volunteerId, Long requestId, BigDecimal amount, String requestTitle) {
        Wallet reqWallet = getWallet(requesterId);
        BigDecimal transferable = reqWallet.getHeldCredits().min(amount);
        BigDecimal reqNewHeld = reqWallet.getHeldCredits().subtract(transferable);
        walletRepository.updateBalances(requesterId, reqWallet.getAvailableCredits(), reqNewHeld);
        walletRepository.insertTransaction(
                requesterId, requestId, "SPEND", transferable.negate(), reqWallet.getAvailableCredits(),
                "Completed request settled: " + requestTitle
        );

        Wallet volWallet = getWallet(volunteerId);
        BigDecimal volNewAvail = volWallet.getAvailableCredits().add(transferable);
        walletRepository.updateBalances(volunteerId, volNewAvail, volWallet.getHeldCredits());
        walletRepository.insertTransaction(
                volunteerId, requestId, "EARN", transferable, volNewAvail,
                "Earned time credits for helping: " + requestTitle
        );
    }

    // Method overloading: simple community pool grant
    @Transactional
    public void creditAccount(Long userId, BigDecimal amount, String description) {
        creditAccount(userId, null, "POOL_GRANT", amount, description);
    }

    // Method overloading: detailed credit/debit adjustment
    @Transactional
    public void creditAccount(Long userId, Long requestId, String txType, BigDecimal amount, String description) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) == 0) {
            throw new BusinessRuleException("Credit amount must be non-zero");
        }
        Wallet wallet = getWallet(userId);
        BigDecimal newAvailable = wallet.getAvailableCredits().add(amount);
        if (newAvailable.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("Adjustment would make available credits negative");
        }
        walletRepository.updateBalances(userId, newAvailable, wallet.getHeldCredits());
        walletRepository.insertTransaction(userId, requestId, txType, amount, newAvailable, description);
    }
}
