package vn.finora.budget.service;

import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.finora.budget.repository.BudgetRepository;
import vn.finora.category.service.CategoryUsage;
import vn.finora.common.error.ErrorCode;

@Component
class BudgetCategoryUsage implements CategoryUsage {

    private final BudgetRepository budgets;

    BudgetCategoryUsage(BudgetRepository budgets) {
        this.budgets = budgets;
    }

    @Override
    public Optional<ErrorCode> find(Long userId, Long categoryId) {
        return budgets.existsByUserIdAndCategoryId(userId, categoryId) ? Optional.of(ErrorCode.CATEGORY_IN_USE) : Optional.empty();
    }
}
