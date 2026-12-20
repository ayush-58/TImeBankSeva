package com.timebankseva.repository;

import com.timebankseva.model.Wallet;
import com.timebankseva.model.WalletTransaction;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class WalletRepository {
    private final JdbcTemplate jdbc;

    private final RowMapper<Wallet> walletMapper = (rs, rowNum) -> {
        Wallet w = new Wallet();
        w.setId(rs.getLong("id"));
        w.setUserId(rs.getLong("user_id"));
        w.setAvailableCredits(rs.getBigDecimal("available_credits"));
        w.setHeldCredits(rs.getBigDecimal("held_credits"));
        Timestamp ts = rs.getTimestamp("updated_at");
        if (ts != null) w.setUpdatedAt(ts.toInstant());
        return w;
    };

    private final RowMapper<WalletTransaction> txMapper = (rs, rowNum) -> {
        WalletTransaction tx = new WalletTransaction();
        tx.setId(rs.getLong("id"));
        tx.setUserId(rs.getLong("user_id"));
        long reqId = rs.getLong("request_id");
        tx.setRequestId(rs.wasNull() ? null : reqId);
        tx.setTxType(rs.getString("tx_type"));
        tx.setAmount(rs.getBigDecimal("amount"));
        tx.setBalanceAfter(rs.getBigDecimal("balance_after"));
        tx.setDescription(rs.getString("description"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) tx.setCreatedAt(ts.toInstant());
        return tx;
    };

    public WalletRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Wallet> findByUserId(Long userId) {
        List<Wallet> list = jdbc.query("SELECT * FROM wallets WHERE user_id = ?", walletMapper, userId);
        return list.stream().findFirst();
    }

    public void createWallet(Long userId, BigDecimal initialAvailable) {
        jdbc.update("INSERT INTO wallets (user_id, available_credits, held_credits) VALUES (?, ?, 0.00)",
                userId, initialAvailable);
    }

    public void updateBalances(Long userId, BigDecimal available, BigDecimal held) {
        jdbc.update("UPDATE wallets SET available_credits = ?, held_credits = ? WHERE user_id = ?",
                available, held, userId);
    }

    public void insertTransaction(Long userId, Long requestId, String txType, BigDecimal amount, BigDecimal balanceAfter, String description) {
        jdbc.update("""
            INSERT INTO wallet_transactions (user_id, request_id, tx_type, amount, balance_after, description)
            VALUES (?, ?, ?, ?, ?, ?)
            """, userId, requestId, txType, amount, balanceAfter, description);
    }

    public List<WalletTransaction> findTransactionsByUserId(Long userId) {
        return jdbc.query(
                "SELECT * FROM wallet_transactions WHERE user_id = ? ORDER BY created_at DESC, id DESC",
                txMapper, userId
        );
    }
}
