package vn.finora.report.service;

import java.util.EnumSet;
import java.util.Set;
import vn.finora.common.time.DateRange;
import vn.finora.transaction.entity.TransactionType;

/** Bộ lọc chung của các báo cáo thu chi; tập rỗng nghĩa là không lọc theo trường đó. */
public record ReportFilter(DateRange range, Set<Long> walletIds, Set<Long> categoryIds, Set<TransactionType> types) {

    private static final Set<TransactionType> INCOME_AND_EXPENSE = Set.of(TransactionType.INCOME, TransactionType.EXPENSE);

    /** Thu chi chỉ gồm INCOME và EXPENSE, nên loại khác trong bộ lọc không có tác dụng (docs/API_SPECIFICATION.md §12). */
    public ReportFilter {
        Set<TransactionType> counted = EnumSet.noneOf(TransactionType.class);
        counted.addAll(types);
        counted.retainAll(INCOME_AND_EXPENSE);
        types = counted.isEmpty() ? INCOME_AND_EXPENSE : Set.copyOf(counted);
    }

    public static ReportFilter of(DateRange range) {
        return new ReportFilter(range, Set.of(), Set.of(), Set.of());
    }

    Long[] walletArray() {
        return walletIds.toArray(Long[]::new);
    }

    Long[] categoryArray() {
        return categoryIds.toArray(Long[]::new);
    }

    String[] typeArray() {
        return types.stream().map(Enum::name).toArray(String[]::new);
    }
}
