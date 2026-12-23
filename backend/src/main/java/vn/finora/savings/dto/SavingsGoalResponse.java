package vn.finora.savings.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import vn.finora.common.time.AppClock;
import vn.finora.savings.entity.GoalStatus;
import vn.finora.savings.entity.SavingsGoal;
import vn.finora.wallet.entity.Wallet;
import vn.finora.wallet.entity.WalletStatus;

public record SavingsGoalResponse(Long id, String name, String description, BigDecimal targetAmount, BigDecimal currentAmount,
        BigDecimal remainingAmount, BigDecimal progressPercent, WalletRef wallet, LocalDate startDate, LocalDate targetDate,
        GoalStatus status, OffsetDateTime completedAt, OffsetDateTime createdAt, OffsetDateTime updatedAt, long version) {

    public record WalletRef(Long id, String name, WalletStatus status) {
    }

    public static SavingsGoalResponse of(SavingsGoal goal, Wallet wallet) {
        BigDecimal target = goal.getTargetAmount();
        BigDecimal current = wallet.getCurrentBalance();
        return new SavingsGoalResponse(goal.getId(), goal.getName(), goal.getDescription(), target, current,
                target.subtract(current).max(BigDecimal.ZERO),
                // Làm tròn xuống để không hiện 100% khi vẫn còn thiếu tiền
                current.movePointRight(2).divide(target, 2, RoundingMode.DOWN),
                new WalletRef(wallet.getId(), wallet.getName(), wallet.getStatus()), goal.getStartDate(), goal.getTargetDate(),
                goal.getStatus(), AppClock.toLocal(goal.getCompletedAt()), AppClock.toLocal(goal.getCreatedAt()),
                AppClock.toLocal(goal.getUpdatedAt()), goal.getVersion());
    }
}
