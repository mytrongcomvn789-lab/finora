package vn.finora.report.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.category.entity.CategoryStatus;
import vn.finora.category.entity.CategoryType;
import vn.finora.common.time.DateRange;
import vn.finora.report.repository.ReportRepository;
import vn.finora.report.repository.ReportRepository.BucketTotal;
import vn.finora.report.repository.ReportRepository.CategoryTotal;
import vn.finora.report.repository.ReportRepository.DayTotal;
import vn.finora.report.repository.ReportRepository.MovementTotal;
import vn.finora.report.repository.ReportRepository.TypeTotal;
import vn.finora.report.repository.ReportRepository.WalletEntry;
import vn.finora.transaction.entity.TransactionType;

/**
 * Nơi duy nhất tính thu và chi: Dashboard, báo cáo, ngân sách và file xuất đều gọi vào đây để ra cùng một số (PRD §12.4).
 * Thu chi chỉ tính {@code INCOME} và {@code EXPENSE}; biến động số dư ví tính mọi loại. Không tính giao dịch đã xoá.
 */
@Service
@Transactional(readOnly = true)
public class ReportCalculationService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final ReportRepository reports;

    ReportCalculationService(ReportRepository reports) {
        this.reports = reports;
    }

    public record Totals(BigDecimal income, BigDecimal expense) {

        public BigDecimal net() {
            return income.subtract(expense);
        }
    }

    /** @param percent phần trăm trên tổng, làm tròn 2 chữ số nên cộng lại có thể lệch 100 một chút */
    public record CategoryShare(Long categoryId, String name, String icon, String color, CategoryStatus status, BigDecimal total,
            BigDecimal percent, long count) {
    }

    /** @param start ngày đầu của mốc; mốc tháng luôn là ngày 1, kể cả khi khoảng lọc bắt đầu giữa tháng */
    public record Bucket(LocalDate start, BigDecimal income, BigDecimal expense) {

        public BigDecimal net() {
            return income.subtract(expense);
        }
    }

    /**
     * Biến động của một ví theo loại giao dịch.
     *
     * @param byType tổng có dấu, đủ mọi loại; loại không phát sinh thì bằng 0
     * @param count số bút toán
     */
    public record WalletFlow(BigDecimal totalIn, BigDecimal totalOut, Map<TransactionType, BigDecimal> byType, long count) {
    }

    /** @param opening số dư cuối ngày trước khoảng; {@code days} có đủ mọi ngày trong khoảng */
    public record WalletMovements(BigDecimal opening, List<DayBalance> days) {

        public BigDecimal closing() {
            return days.getLast().balance();
        }
    }

    public record DayBalance(LocalDate date, BigDecimal balance) {
    }

    /** @param categoryId null là mọi danh mục */
    public record ExpenseScope(Long categoryId, DateRange range) {
    }

    /** Tổng chi của từng phạm vi, cùng thứ tự với {@code scopes}; chỉ một truy vấn. */
    public List<BigDecimal> expenses(Long userId, List<ExpenseScope> scopes) {
        return reports.sumExpenses(userId,
                scopes.stream().map(ExpenseScope::categoryId).toArray(Long[]::new),
                scopes.stream().map(scope -> scope.range().from()).toArray(LocalDate[]::new),
                scopes.stream().map(scope -> scope.range().to()).toArray(LocalDate[]::new));
    }

    public Totals totals(Long userId, DateRange range) {
        Map<TransactionType, BigDecimal> totals = new EnumMap<>(TransactionType.class);
        for (TypeTotal row : reports.sumByType(userId, range.from(), range.to())) {
            totals.put(row.type(), row.total());
        }
        return new Totals(totals.getOrDefault(TransactionType.INCOME, BigDecimal.ZERO),
                totals.getOrDefault(TransactionType.EXPENSE, BigDecimal.ZERO));
    }

    /** Từ danh mục nhiều nhất tới ít nhất; gồm cả danh mục đã lưu trữ, không gồm danh mục không có giao dịch. */
    public List<CategoryShare> byCategory(Long userId, CategoryType type, ReportFilter filter) {
        List<CategoryTotal> rows = reports.sumByCategory(userId, type.name(), filter.range().from(), filter.range().to(),
                filter.walletArray(), filter.categoryArray());
        BigDecimal total = sum(rows, CategoryTotal::getTotal);
        return rows.stream()
                .map(row -> new CategoryShare(row.getId(), row.getName(), row.getIcon(), row.getColor(), CategoryStatus.valueOf(row.getStatus()),
                        row.getTotal(), row.getTotal().multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP), row.getCount()))
                .toList();
    }

    /** Đủ mọi mốc trong khoảng theo thứ tự thời gian; mốc không có giao dịch thì bằng 0. */
    public List<Bucket> series(Long userId, BucketUnit unit, ReportFilter filter) {
        DateRange range = filter.range();
        Map<LocalDate, BucketTotal> found = reports.sumByBucket(userId, unit.sqlName(), range.from(), range.to(), filter.typeArray(),
                        filter.walletArray(), filter.categoryArray()).stream()
                .collect(Collectors.toMap(BucketTotal::getBucket, Function.identity()));
        List<Bucket> series = new ArrayList<>();
        for (LocalDate start = unit.startOf(range.from()); !start.isAfter(range.to()); start = unit.next(start)) {
            BucketTotal row = found.get(start);
            series.add(row == null ? new Bucket(start, BigDecimal.ZERO, BigDecimal.ZERO) : new Bucket(start, row.getIncome(), row.getExpense()));
        }
        return series;
    }

    /** Cộng từ chính các mốc của {@link #series}, để tổng và từng dòng luôn khớp nhau. */
    public static Totals totalsOf(List<Bucket> series) {
        return new Totals(sum(series, Bucket::income), sum(series, Bucket::expense));
    }

    /** Số dư cuối mỗi ngày theo sổ cái; ngày không có giao dịch thì bằng ngày trước. */
    public WalletMovements walletMovements(Long userId, Long walletId, DateRange range) {
        LocalDate before = range.from().minusDays(1);
        Map<LocalDate, BigDecimal> changes = reports.sumWalletByDay(userId, walletId, before, range.to()).stream()
                .collect(Collectors.toMap(DayTotal::getDay, DayTotal::getAmount));
        BigDecimal opening = changes.getOrDefault(before, BigDecimal.ZERO);
        List<DayBalance> days = new ArrayList<>();
        BigDecimal balance = opening;
        for (LocalDate date = range.from(); !date.isAfter(range.to()); date = date.plusDays(1)) {
            balance = balance.add(changes.getOrDefault(date, BigDecimal.ZERO));
            days.add(new DayBalance(date, balance));
        }
        return new WalletMovements(opening, days);
    }

    public WalletFlow walletFlow(Long userId, Long walletId, DateRange range) {
        List<MovementTotal> rows = reports.sumWalletByType(userId, walletId, range.from(), range.to());
        Map<TransactionType, BigDecimal> byType = new EnumMap<>(TransactionType.class);
        for (TransactionType type : TransactionType.values()) {
            byType.put(type, BigDecimal.ZERO);
        }
        rows.forEach(row -> byType.put(TransactionType.valueOf(row.getType()), row.getNet()));
        return new WalletFlow(sum(rows, MovementTotal::getIncoming), sum(rows, MovementTotal::getOutgoing), byType,
                rows.stream().mapToLong(MovementTotal::getCount).sum());
    }

    /** Từng bút toán của ví, từ cũ tới mới, kèm số dư ngay sau đó. */
    public List<WalletEntry> walletEntries(Long userId, Long walletId, DateRange range, int page, int size) {
        return reports.findWalletEntries(userId, walletId, range.from(), range.to(), size, (long) page * size);
    }

    private static <T> BigDecimal sum(List<T> rows, Function<T, BigDecimal> amount) {
        return rows.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
