package vn.finora.report.service;

import java.time.YearMonth;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.category.entity.CategoryType;
import vn.finora.common.time.DateRange;
import vn.finora.report.dto.OverviewResponse;
import vn.finora.report.dto.OverviewResponse.CategoryExpense;
import vn.finora.report.dto.OverviewResponse.MonthlyExpense;
import vn.finora.report.dto.OverviewResponse.NegativeWallet;
import vn.finora.report.dto.OverviewResponse.SeriesPoint;
import vn.finora.report.service.ReportCalculationService.Totals;
import vn.finora.wallet.service.WalletService;

/** Ghép số liệu cho trang Tổng quan. */
@Service
public class OverviewService {

    private static final int TREND_MONTHS = 6;

    private final ReportCalculationService calculations;
    private final WalletService wallets;
    private final OverviewBudgets budgets;

    OverviewService(ReportCalculationService calculations, WalletService wallets, OverviewBudgets budgets) {
        this.calculations = calculations;
        this.wallets = wallets;
        this.budgets = budgets;
    }

    @Transactional(readOnly = true)
    public OverviewResponse overview(Long userId, DateRange range) {
        Totals totals = calculations.totals(userId, range);
        BucketUnit unit = BucketUnit.fitting(range);
        YearMonth lastMonth = YearMonth.from(range.to());
        DateRange trend = new DateRange(lastMonth.minusMonths(TREND_MONTHS - 1L).atDay(1), lastMonth.atEndOfMonth());
        return new OverviewResponse(range.from(), range.to(), wallets.totalBalance(userId), totals.income(), totals.expense(), totals.net(),
                calculations.series(userId, unit, ReportFilter.of(range)).stream()
                        .map(bucket -> new SeriesPoint(bucket.start(), bucket.income(), bucket.expense())).toList(),
                unit,
                calculations.byCategory(userId, CategoryType.EXPENSE, ReportFilter.of(range)).stream()
                        .map(c -> new CategoryExpense(c.categoryId(), c.name(), c.color(), c.icon(), c.total(), c.percent())).toList(),
                calculations.series(userId, BucketUnit.MONTH, ReportFilter.of(trend)).stream()
                        .map(bucket -> new MonthlyExpense(YearMonth.from(bucket.start()), bucket.expense())).toList(),
                budgets.current(userId),
                wallets.findNegative(userId).stream()
                        .map(wallet -> new NegativeWallet(wallet.getId(), wallet.getName(), wallet.getCurrentBalance())).toList());
    }
}
