package vn.finora.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import vn.finora.report.service.BucketUnit;

public record OverviewResponse(LocalDate from, LocalDate to, BigDecimal totalBalance, BigDecimal totalIncome, BigDecimal totalExpense,
        BigDecimal netCashFlow, List<SeriesPoint> incomeExpenseSeries, BucketUnit bucketUnit, List<CategoryExpense> expenseByCategory,
        List<MonthlyExpense> monthlyExpenseTrend, List<BudgetUsage> budgets, List<NegativeWallet> negativeWallets) {

    public record SeriesPoint(LocalDate bucket, BigDecimal income, BigDecimal expense) {
    }

    public record CategoryExpense(Long categoryId, String name, String color, String icon, BigDecimal total, BigDecimal percent) {
    }

    public record MonthlyExpense(YearMonth month, BigDecimal expense) {
    }

    /** @param level mức cảnh báo, xem docs/API_SPECIFICATION.md §8 */
    public record BudgetUsage(Long budgetId, String name, BigDecimal amount, BigDecimal spent, BigDecimal usagePercent, String level) {
    }

    public record NegativeWallet(Long id, String name, BigDecimal currentBalance) {
    }
}
