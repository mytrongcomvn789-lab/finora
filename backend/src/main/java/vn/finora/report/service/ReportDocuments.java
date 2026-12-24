package vn.finora.report.service;

import static vn.finora.report.service.ReportDocument.Format.COUNT;
import static vn.finora.report.service.ReportDocument.Format.DATE;
import static vn.finora.report.service.ReportDocument.Format.LONG_TEXT;
import static vn.finora.report.service.ReportDocument.Format.MONEY;
import static vn.finora.report.service.ReportDocument.Format.MONTH;
import static vn.finora.report.service.ReportDocument.Format.PERCENT;
import static vn.finora.report.service.ReportDocument.Format.TEXT;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.category.entity.Category;
import vn.finora.category.entity.CategoryType;
import vn.finora.category.service.CategoryService;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.web.PageResponse;
import vn.finora.report.dto.CashFlowResponse;
import vn.finora.report.dto.CategoryReportResponse;
import vn.finora.report.dto.ExportReport;
import vn.finora.report.dto.IncomeExpenseResponse;
import vn.finora.report.dto.WalletReportResponse;
import vn.finora.report.service.ReportDocument.Column;
import vn.finora.report.service.ReportDocument.Filter;
import vn.finora.report.service.ReportDocument.Total;
import vn.finora.settings.service.SettingsService;
import vn.finora.settings.service.UserFormat;
import vn.finora.transaction.dto.TransactionFilter;
import vn.finora.transaction.dto.TransactionResponse;
import vn.finora.transaction.dto.TransactionResponse.WalletRef;
import vn.finora.transaction.entity.TransactionType;
import vn.finora.transaction.service.TransactionService;
import vn.finora.wallet.entity.Wallet;
import vn.finora.wallet.service.WalletService;

/** Dựng nội dung file từ đúng các service mà API báo cáo dùng, nên số trong file luôn khớp với màn hình. */
@Component
class ReportDocuments {

    /** PRD A36. */
    static final int MAX_ROWS = 10_000;

    private final IncomeExpenseReportService incomeExpense;
    private final WalletReportService walletReport;
    private final TransactionService transactions;
    private final WalletService wallets;
    private final CategoryService categories;
    private final SettingsService settings;
    private final Clock clock;

    ReportDocuments(IncomeExpenseReportService incomeExpense, WalletReportService walletReport, TransactionService transactions,
            WalletService wallets, CategoryService categories, SettingsService settings, Clock clock) {
        this.incomeExpense = incomeExpense;
        this.walletReport = walletReport;
        this.transactions = transactions;
        this.wallets = wallets;
        this.categories = categories;
        this.settings = settings;
        this.clock = clock;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ReportDocument build(Long userId, ExportReport report, ExportCriteria criteria) {
        UserFormat format = UserFormat.of(settings.get(userId));
        return switch (report) {
            case INCOME_EXPENSE -> incomeExpense(userId, criteria, format);
            case CATEGORY -> category(userId, criteria, format);
            case CASH_FLOW -> cashFlow(userId, criteria, format);
            case WALLET -> wallet(userId, criteria, format);
            case TRANSACTIONS -> transactions(userId, criteria, format);
        };
    }

    private ReportDocument incomeExpense(Long userId, ExportCriteria criteria, UserFormat format) {
        ReportFilter filter = criteria.toReportFilter();
        IncomeExpenseResponse data = incomeExpense.incomeExpense(userId, criteria.unit(), filter);
        return new ReportDocument("Báo cáo thu chi", "Thu chi", describe(userId, filter, true, format),
                List.of(new Total("Tổng thu", data.totalIncome()), new Total("Tổng chi", data.totalExpense()),
                        new Total("Dòng tiền ròng", data.netCashFlow())),
                List.of(bucketColumn(data.groupBy()), new Column("Thu", MONEY), new Column("Chi", MONEY), new Column("Ròng", MONEY)),
                data.series().stream().map(p -> row(p.bucket(), p.income(), p.expense(), p.net())).toList(),
                row(null, data.totalIncome(), data.totalExpense(), data.netCashFlow()), format);
    }

    private ReportDocument cashFlow(Long userId, ExportCriteria criteria, UserFormat format) {
        ReportFilter filter = criteria.toReportFilter();
        CashFlowResponse data = incomeExpense.cashFlow(userId, criteria.unit(), filter);
        return new ReportDocument("Báo cáo dòng tiền", "Dòng tiền", describe(userId, filter, true, format),
                List.of(new Total("Dòng tiền ròng", data.series().getLast().cumulativeNet())),
                List.of(bucketColumn(data.groupBy()), new Column("Thu", MONEY), new Column("Chi", MONEY), new Column("Ròng", MONEY),
                        new Column("Luỹ kế", MONEY)),
                data.series().stream().map(p -> row(p.bucket(), p.income(), p.expense(), p.net(), p.cumulativeNet())).toList(), null, format);
    }

    private ReportDocument category(Long userId, ExportCriteria criteria, UserFormat format) {
        CategoryType type = criteria.requiredCategoryType();
        ReportFilter filter = criteria.toReportFilter();
        CategoryReportResponse data = incomeExpense.category(userId, type, filter);
        boolean income = type == CategoryType.INCOME;
        return new ReportDocument(income ? "Thu nhập theo danh mục" : "Chi tiêu theo danh mục", "Danh mục",
                describe(userId, filter, false, format), List.of(new Total(income ? "Tổng thu" : "Tổng chi", data.total())),
                List.of(new Column("Danh mục", LONG_TEXT), new Column("Số giao dịch", COUNT), new Column("Số tiền", MONEY),
                        new Column("Tỷ lệ", PERCENT)),
                data.items().stream().map(c -> row(c.name(), c.transactionCount(), c.total(), c.percent())).toList(),
                row(null, data.items().stream().mapToLong(CategoryReportResponse.Item::transactionCount).sum(), data.total(), null), format);
    }

    private ReportDocument wallet(Long userId, ExportCriteria criteria, UserFormat format) {
        WalletReportResponse data = walletReport.report(userId, criteria.singleWallet(), criteria.range(), 0, MAX_ROWS);
        requireExportable(data.entries());
        List<Total> totals = new ArrayList<>(List.of(new Total("Số dư đầu kỳ", data.openingBalance()), new Total("Tổng vào", data.totalIn()),
                new Total("Tổng ra", data.totalOut()), new Total("Số dư cuối kỳ", data.closingBalance())));
        data.byType().forEach((type, amount) -> {
            if (amount.signum() != 0) {
                totals.add(new Total("Trong đó: " + label(type), amount));
            }
        });
        return new ReportDocument("Báo cáo ví " + data.wallet().name(), "Ví", List.of(period(data.from(), data.to(), format), exportedOn(format)),
                totals,
                List.of(new Column("Ngày", DATE), new Column("Loại", TEXT), new Column("Tên giao dịch", LONG_TEXT), new Column("Số tiền", MONEY),
                        new Column("Số dư sau giao dịch", MONEY)),
                data.entries().items().stream().map(e -> row(e.date(), label(e.type()), e.displayTitle(), e.amount(), e.balanceAfter())).toList(),
                null, format);
    }

    /** Số tiền ghi như trong app lưu: thu, chi, chuyển tiền luôn dương, cột Loại cho biết chiều; điều chỉnh có dấu. */
    private ReportDocument transactions(Long userId, ExportCriteria criteria, UserFormat format) {
        TransactionFilter filter = criteria.transactions();
        PageResponse<TransactionResponse> found = transactions.list(userId, filter, 0, MAX_ROWS, criteria.sort());
        requireExportable(found);
        List<Filter> filters = new ArrayList<>();
        filters.add(period(filter.from(), filter.to(), format));
        addNames(filters, userId, filter.walletId() == null ? Set.of() : Set.of(filter.walletId()), filter.categoryIds());
        addTypes(filters, filter.types());
        if (filter.minAmount() != null) {
            filters.add(new Filter("Số tiền từ", format.money(filter.minAmount())));
        }
        if (filter.maxAmount() != null) {
            filters.add(new Filter("Số tiền đến", format.money(filter.maxAmount())));
        }
        if (filter.keyword() != null) {
            filters.add(new Filter("Từ khoá", filter.keyword()));
        }
        filters.add(new Filter("Số giao dịch", String.valueOf(found.totalElements())));
        filters.add(exportedOn(format));
        return new ReportDocument("Danh sách giao dịch", "Giao dịch", filters, List.of(),
                List.of(new Column("Ngày", DATE), new Column("Loại", TEXT), new Column("Tên giao dịch", LONG_TEXT), new Column("Danh mục", TEXT),
                        new Column("Ví", TEXT), new Column("Ví nhận", TEXT), new Column("Số tiền", MONEY), new Column("Ghi chú", LONG_TEXT)),
                found.items().stream().map(t -> row(t.transactionDate(), label(t.type()), t.displayTitle(),
                        t.category() == null ? null : t.category().name(), name(t.wallet()), name(t.toWallet()), t.amount(), t.note())).toList(),
                null, format);
    }

    /** Không cắt bớt âm thầm: file thiếu dòng mà không ai biết thì tệ hơn là báo lỗi. */
    private static void requireExportable(PageResponse<?> page) {
        if (page.totalElements() > MAX_ROWS) {
            throw ApiException.onField(ErrorCode.REPORT_RANGE_TOO_LARGE, "to",
                    "Có hơn 10.000 giao dịch, vui lòng chọn khoảng thời gian ngắn hơn hoặc lọc thêm");
        }
    }

    private List<Filter> describe(Long userId, ReportFilter filter, boolean withTypes, UserFormat format) {
        List<Filter> filters = new ArrayList<>();
        filters.add(period(filter.range().from(), filter.range().to(), format));
        addNames(filters, userId, filter.walletIds(), filter.categoryIds());
        if (withTypes && filter.types().size() == 1) {
            addTypes(filters, filter.types());
        }
        filters.add(exportedOn(format));
        return filters;
    }

    private void addNames(List<Filter> filters, Long userId, Set<Long> walletIds, Set<Long> categoryIds) {
        if (!walletIds.isEmpty()) {
            filters.add(new Filter("Ví", join(wallets.findAll(userId, walletIds).values().stream().map(Wallet::getName).toList())));
        }
        if (!categoryIds.isEmpty()) {
            filters.add(new Filter("Danh mục", join(categories.findAll(userId, categoryIds).values().stream().map(Category::getName).toList())));
        }
    }

    private static void addTypes(List<Filter> filters, Set<TransactionType> types) {
        if (!types.isEmpty()) {
            filters.add(new Filter("Loại", join(types.stream().map(ReportDocuments::label).toList())));
        }
    }

    /** Ví hay danh mục trong bộ lọc có thể đã bị xoá. */
    private static String join(Collection<String> names) {
        return names.isEmpty() ? "Không tìm thấy" : names.stream().sorted().collect(Collectors.joining(", "));
    }

    private static Filter period(LocalDate from, LocalDate to, UserFormat format) {
        String text = from == null && to == null ? "Tất cả"
                : from == null ? "Đến " + format.date(to)
                : to == null ? "Từ " + format.date(from)
                : format.date(from) + " – " + format.date(to);
        return new Filter("Thời gian", text);
    }

    private Filter exportedOn(UserFormat format) {
        return new Filter("Ngày xuất", format.date(LocalDate.now(clock)));
    }

    private static Column bucketColumn(BucketUnit unit) {
        return switch (unit) {
            case DAY -> new Column("Ngày", DATE);
            case WEEK -> new Column("Tuần từ ngày", DATE);
            case MONTH -> new Column("Tháng", MONTH);
        };
    }

    private static String label(TransactionType type) {
        return switch (type) {
            case INCOME -> "Thu";
            case EXPENSE -> "Chi";
            case TRANSFER -> "Chuyển tiền";
            case ADJUSTMENT -> "Điều chỉnh số dư";
        };
    }

    private static String name(WalletRef wallet) {
        return wallet == null ? null : wallet.name();
    }

    /** {@code List.of} không nhận null. */
    private static List<Object> row(Object... values) {
        return Arrays.asList(values);
    }
}
