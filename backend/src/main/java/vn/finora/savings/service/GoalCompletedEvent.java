package vn.finora.savings.service;

import java.math.BigDecimal;
import vn.finora.savings.entity.SavingsGoal;

/** Mục tiêu tự hoàn thành vì đã đủ tiền; người dùng tự đánh dấu hoàn thành thì không phát. */
public record GoalCompletedEvent(Long userId, Long goalId, String name, BigDecimal targetAmount) {

    static GoalCompletedEvent of(Long userId, SavingsGoal goal) {
        return new GoalCompletedEvent(userId, goal.getId(), goal.getName(), goal.getTargetAmount());
    }
}
