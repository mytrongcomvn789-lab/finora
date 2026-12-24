package vn.finora.notification.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;
import vn.finora.budget.dto.BudgetLevel;
import vn.finora.budget.dto.BudgetResponse;
import vn.finora.budget.dto.BudgetResponse.PeriodUsage;
import vn.finora.budget.service.BudgetService;
import vn.finora.notification.entity.NotificationType;
import vn.finora.notification.service.NotificationSender.Message;
import vn.finora.settings.service.UserFormat;
import vn.finora.transaction.entity.TransactionType;
import vn.finora.transaction.service.ExpenseRecordedEvent;
import vn.finora.transaction.service.TransactionSnapshot;

/** Báo khi một khoản chi đưa ngân sách của kỳ hiện tại tới ngưỡng; mỗi ngưỡng một lần mỗi kỳ (PRD A18). */
@Component
class BudgetNotifications {

    private final BudgetService budgets;
    private final NotificationSender sender;

    BudgetNotifications(BudgetService budgets, NotificationSender sender) {
        this.budgets = budgets;
        this.sender = sender;
    }

    @AfterCommitListener
    public void on(ExpenseRecordedEvent event) {
        budgets.list(event.userId(), null).stream()
                .filter(budget -> budget.isActive() && budget.currentPeriod().level() != BudgetLevel.NORMAL)
                // Chỉ báo khi khoản chi làm mức dùng tăng: sửa giảm số tiền hay chi ở kỳ đã qua thì không
                .filter(budget -> spentIn(budget, event.after()).compareTo(spentIn(budget, event.before())) > 0)
                .forEach(budget -> send(event.userId(), budget));
    }

    /** Phần của giao dịch được tính vào kỳ hiện tại của ngân sách. */
    private static BigDecimal spentIn(BudgetResponse budget, TransactionSnapshot transaction) {
        boolean counted = transaction != null && transaction.type() == TransactionType.EXPENSE
                && (budget.category() == null || budget.category().id().equals(transaction.categoryId()))
                && !transaction.transactionDate().isBefore(budget.currentPeriod().periodStart())
                && !transaction.transactionDate().isAfter(budget.currentPeriod().periodEnd());
        return counted ? transaction.amount() : BigDecimal.ZERO;
    }

    private void send(Long userId, BudgetResponse budget) {
        PeriodUsage usage = budget.currentPeriod();
        boolean exceeded = usage.level() == BudgetLevel.EXCEEDED;
        sender.send(userId, exceeded ? NotificationType.BUDGET_EXCEEDED : NotificationType.BUDGET_NEAR_LIMIT,
                "budget:%d:%s:%s".formatted(budget.id(), usage.periodStart(), usage.level()),
                format -> new Message(exceeded ? "Đã dùng hết ngân sách" : "Ngân sách sắp hết", body(budget, usage, exceeded, format),
                        "/budgets/" + budget.id()));
    }

    private static String body(BudgetResponse budget, PeriodUsage usage, boolean exceeded, UserFormat format) {
        String spent = "Đã chi %s trên %s".formatted(format.money(usage.spent()), format.money(budget.amount()));
        if (!exceeded) {
            // Làm tròn xuống: 99,99% không được hiện thành 100%
            return "Ngân sách \"%s\" đã dùng %s%%. %s, còn %s.".formatted(budget.name(),
                    usage.usagePercent().setScale(0, RoundingMode.DOWN), spent, format.money(usage.remaining()));
        }
        return "Ngân sách \"%s\" đã hết. %s%s.".formatted(budget.name(), spent,
                usage.remaining().signum() < 0 ? ", vượt " + format.money(usage.remaining().negate()) : "");
    }
}
