package vn.finora.budget.service;

import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;
import vn.finora.budget.dto.BudgetResponse;
import vn.finora.report.dto.OverviewResponse.BudgetUsage;
import vn.finora.report.service.OverviewBudgets;

@Component
class DashboardBudgets implements OverviewBudgets {

    private final BudgetService budgets;

    DashboardBudgets(BudgetService budgets) {
        this.budgets = budgets;
    }

    @Override
    public List<BudgetUsage> current(Long userId) {
        return budgets.list(userId, null).stream()
                .filter(BudgetResponse::isActive)
                .map(budget -> new BudgetUsage(budget.id(), budget.name(), budget.amount(), budget.currentPeriod().spent(),
                        budget.currentPeriod().usagePercent(), budget.currentPeriod().level().name()))
                .sorted(Comparator.comparing(BudgetUsage::usagePercent).reversed())
                .toList();
    }
}
