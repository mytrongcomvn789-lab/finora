package vn.finora.recurring.service;

import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.finora.category.service.CategoryUsage;
import vn.finora.common.error.ErrorCode;
import vn.finora.recurring.repository.RecurringTransactionRepository;
import vn.finora.wallet.service.WalletRecurring;

/** Không cho xoá ví, danh mục mà quy tắc định kỳ còn dùng (PRD A35). */
@Component
class RecurringUsage implements CategoryUsage, WalletRecurring {

    private final RecurringTransactionRepository rules;

    RecurringUsage(RecurringTransactionRepository rules) {
        this.rules = rules;
    }

    @Override
    public Optional<ErrorCode> find(Long userId, Long categoryId) {
        return rules.existsByUserIdAndCategoryId(userId, categoryId) ? Optional.of(ErrorCode.CATEGORY_IN_USE) : Optional.empty();
    }

    @Override
    public boolean isUsed(Long userId, Long walletId) {
        return rules.existsOnWallet(userId, walletId);
    }
}
