package vn.finora.wallet.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import vn.finora.common.time.AppClock;
import vn.finora.wallet.entity.Wallet;
import vn.finora.wallet.entity.WalletStatus;
import vn.finora.wallet.entity.WalletType;

/** {@code linkedGoalId} luôn null cho tới khi có mục tiêu tiết kiệm (giai đoạn 5). */
public record WalletResponse(Long id, String name, WalletType type, String description, String currency,
        BigDecimal initialBalance, BigDecimal currentBalance, WalletStatus status, Long linkedGoalId, boolean isNegative,
        OffsetDateTime createdAt, OffsetDateTime updatedAt, OffsetDateTime archivedAt, long version) {

    public static WalletResponse of(Wallet wallet, BigDecimal initialBalance) {
        return new WalletResponse(wallet.getId(), wallet.getName(), wallet.getType(), wallet.getDescription(), wallet.getCurrency(),
                initialBalance, wallet.getCurrentBalance(), wallet.getStatus(), null, wallet.getCurrentBalance().signum() < 0,
                AppClock.toLocal(wallet.getCreatedAt()), AppClock.toLocal(wallet.getUpdatedAt()),
                AppClock.toLocal(wallet.getArchivedAt()), wallet.getVersion());
    }
}
