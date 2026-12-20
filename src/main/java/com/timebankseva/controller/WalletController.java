package com.timebankseva.controller;

import com.timebankseva.config.AuthInterceptor;
import com.timebankseva.model.Wallet;
import com.timebankseva.model.WalletTransaction;
import com.timebankseva.service.WalletService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {
    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping
    public Map<String, Object> myWallet(HttpSession session) {
        Long userId = (Long) session.getAttribute(AuthInterceptor.SESSION_USER_ID);
        Wallet wallet = walletService.getWallet(userId);
        List<WalletTransaction> transactions = walletService.getTransactions(userId);
        return Map.of("wallet", wallet, "transactions", transactions);
    }
}
