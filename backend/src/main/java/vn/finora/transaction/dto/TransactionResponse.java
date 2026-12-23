package vn.finora.transaction.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import vn.finora.category.entity.CategoryStatus;
import vn.finora.transaction.entity.TransactionType;
import vn.finora.wallet.entity.WalletType;

public record TransactionResponse(Long id, TransactionType type, WalletRef wallet, WalletRef toWallet, CategoryRef category,
        BigDecimal amount, String title, String displayTitle, String note, LocalDate transactionDate, boolean isOpeningBalance,
        Long recurringTransactionId, List<GoalLink> goalLinks, OffsetDateTime createdAt, OffsetDateTime updatedAt,
        OffsetDateTime deletedAt, long version) {

    public record WalletRef(Long id, String name, WalletType type) {
    }

    public record CategoryRef(Long id, String name, String icon, String color, CategoryStatus status) {
    }

    /** Mục tiêu mà giao dịch này góp vào (DEPOSIT) hoặc rút ra (WITHDRAWAL). */
    public record GoalLink(Long goalId, String goalName, String direction) {
    }
}
