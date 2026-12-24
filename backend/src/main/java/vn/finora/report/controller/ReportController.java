package vn.finora.report.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Set;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.category.entity.CategoryType;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.common.time.DateRange;
import vn.finora.common.web.PageResponse;
import vn.finora.report.dto.CashFlowResponse;
import vn.finora.report.dto.CategoryReportResponse;
import vn.finora.report.dto.IncomeExpenseResponse;
import vn.finora.report.dto.OverviewResponse;
import vn.finora.report.dto.WalletReportResponse;
import vn.finora.report.service.BucketUnit;
import vn.finora.report.service.IncomeExpenseReportService;
import vn.finora.report.service.OverviewService;
import vn.finora.report.service.ReportFilter;
import vn.finora.report.service.ReportRange;
import vn.finora.report.service.WalletReportService;
import vn.finora.transaction.entity.TransactionType;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final OverviewService overview;
    private final IncomeExpenseReportService incomeExpense;
    private final WalletReportService walletReport;
    private final Clock clock;

    ReportController(OverviewService overview, IncomeExpenseReportService incomeExpense, WalletReportService walletReport, Clock clock) {
        this.overview = overview;
        this.incomeExpense = incomeExpense;
        this.walletReport = walletReport;
        this.clock = clock;
    }

    @GetMapping("/overview")
    OverviewResponse overview(@AuthenticatedUserId Long userId, @RequestParam(defaultValue = "THIS_MONTH") ReportRange range,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return overview.overview(userId, range.resolve(LocalDate.now(clock), from, to));
    }

    @GetMapping("/income-expense")
    IncomeExpenseResponse incomeExpense(@AuthenticatedUserId Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "") Set<Long> walletId,
            @RequestParam(defaultValue = "") Set<Long> categoryId,
            @RequestParam(defaultValue = "") Set<TransactionType> type,
            @RequestParam(required = false) BucketUnit groupBy) {
        DateRange range = ReportRange.custom(from, to);
        return incomeExpense.incomeExpense(userId, BucketUnit.orFitting(groupBy, range), new ReportFilter(range, walletId, categoryId, type));
    }

    @GetMapping("/cash-flow")
    CashFlowResponse cashFlow(@AuthenticatedUserId Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "") Set<Long> walletId,
            @RequestParam(defaultValue = "") Set<Long> categoryId,
            @RequestParam(defaultValue = "") Set<TransactionType> type,
            @RequestParam(required = false) BucketUnit groupBy) {
        DateRange range = ReportRange.custom(from, to);
        return incomeExpense.cashFlow(userId, BucketUnit.orFitting(groupBy, range), new ReportFilter(range, walletId, categoryId, type));
    }

    @GetMapping("/category")
    CategoryReportResponse category(@AuthenticatedUserId Long userId, @RequestParam CategoryType categoryType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "") Set<Long> walletId,
            @RequestParam(defaultValue = "") Set<Long> categoryId) {
        return incomeExpense.category(userId, categoryType, new ReportFilter(ReportRange.custom(from, to), walletId, categoryId, Set.of()));
    }

    @GetMapping("/wallet")
    WalletReportResponse wallet(@AuthenticatedUserId Long userId, @RequestParam Long walletId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) @Max(PageResponse.MAX_PAGE) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        return walletReport.report(userId, walletId, ReportRange.custom(from, to), page, size);
    }
}
