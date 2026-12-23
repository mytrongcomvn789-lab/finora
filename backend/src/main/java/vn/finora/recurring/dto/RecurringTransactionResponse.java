package vn.finora.recurring.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import vn.finora.category.entity.Category;
import vn.finora.category.entity.CategoryStatus;
import vn.finora.common.time.AppClock;
import vn.finora.recurring.entity.RecurringFrequency;
import vn.finora.recurring.entity.RecurringMode;
import vn.finora.recurring.entity.RecurringStatus;
import vn.finora.recurring.entity.RecurringTransaction;
import vn.finora.recurring.entity.RecurringTransactionType;
import vn.finora.wallet.entity.Wallet;
import vn.finora.wallet.entity.WalletStatus;

/** @param pendingCount số kỳ đang chờ xác nhận và chưa hết hạn */
public record RecurringTransactionResponse(Long id, String name, RecurringTransactionType type, BigDecimal amount, WalletRef wallet,
        WalletRef toWallet, CategoryRef category, String note, RecurringFrequency frequency, RecurringMode mode, LocalDate startDate,
        LocalDate endDate, LocalDate nextRunDate, RecurringStatus status, int pendingCount, OffsetDateTime createdAt,
        OffsetDateTime updatedAt, long version) {

    public record WalletRef(Long id, String name, WalletStatus status) {

        private static WalletRef of(Wallet wallet) {
            return wallet == null ? null : new WalletRef(wallet.getId(), wallet.getName(), wallet.getStatus());
        }
    }

    public record CategoryRef(Long id, String name, String icon, String color, CategoryStatus status) {

        private static CategoryRef of(Category category) {
            return category == null ? null
                    : new CategoryRef(category.getId(), category.getName(), category.getIcon(), category.getColor(), category.getStatus());
        }
    }

    public static RecurringTransactionResponse of(RecurringTransaction rule, Wallet wallet, Wallet toWallet, Category category,
            int pendingCount) {
        return new RecurringTransactionResponse(rule.getId(), rule.getName(), rule.getType(), rule.getAmount(), WalletRef.of(wallet),
                WalletRef.of(toWallet), CategoryRef.of(category), rule.getNote(), rule.getFrequency(), rule.getMode(), rule.getStartDate(),
                rule.getEndDate(), rule.getNextRunDate(), rule.getStatus(), pendingCount, AppClock.toLocal(rule.getCreatedAt()),
                AppClock.toLocal(rule.getUpdatedAt()), rule.getVersion());
    }
}
