package vn.finora.report.service;

import java.time.LocalDate;
import java.util.Set;
import org.springframework.data.domain.Sort;
import vn.finora.category.entity.CategoryType;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.time.DateRange;
import vn.finora.transaction.dto.TransactionFilter;

/**
 * Bộ lọc đang xem của báo cáo cần xuất; báo cáo nào chỉ đọc phần của báo cáo đó.
 *
 * @param from null chỉ được phép với danh sách giao dịch, {@code to} cũng vậy
 * @param transactions phần dành cho danh sách giao dịch
 */
public record ExportCriteria(LocalDate from, LocalDate to, Set<Long> walletIds, CategoryType categoryType, BucketUnit groupBy,
        TransactionFilter transactions, Sort sort) {

    ReportFilter toReportFilter() {
        return new ReportFilter(range(), walletIds, transactions.categoryIds(), transactions.types());
    }

    DateRange range() {
        return ReportRange.custom(from, to);
    }

    BucketUnit unit() {
        return BucketUnit.orFitting(groupBy, range());
    }

    Long singleWallet() {
        if (walletIds.size() != 1) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "walletId", "Chọn đúng một ví");
        }
        return walletIds.iterator().next();
    }

    CategoryType requiredCategoryType() {
        if (categoryType == null) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "categoryType", "Chọn danh mục thu hoặc chi");
        }
        return categoryType;
    }
}
