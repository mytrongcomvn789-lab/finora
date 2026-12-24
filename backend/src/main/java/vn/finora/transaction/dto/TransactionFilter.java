package vn.finora.transaction.dto;

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.validation.Dates;
import vn.finora.common.validation.Texts;
import vn.finora.transaction.entity.Transaction;
import vn.finora.transaction.entity.TransactionType;

/** Bộ lọc danh sách giao dịch; trường null hoặc tập rỗng nghĩa là không lọc theo trường đó. */
public record TransactionFilter(LocalDate from, LocalDate to, Set<TransactionType> types, Long walletId, Set<Long> categoryIds,
        BigDecimal minAmount, BigDecimal maxAmount, String keyword) {

    private static final Set<String> SORTABLE = Set.of("transactionDate", "amount", "createdAt");

    public TransactionFilter {
        keyword = Texts.blankToNull(keyword);
        if (from != null) {
            Dates.requireUsable("from", from);
        }
        if (to != null) {
            Dates.requireUsable("to", to);
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "to", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        }
        if (minAmount != null && maxAmount != null && minAmount.compareTo(maxAmount) > 0) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "maxAmount", "Số tiền tối đa phải từ số tiền tối thiểu trở lên");
        }
    }

    /** Chỉ cho sắp xếp theo các trường đã định; thêm id để thứ tự giữa các trang không đổi. */
    public static Sort checkSort(Sort sort) {
        if (!sort.stream().allMatch(order -> SORTABLE.contains(order.getProperty()))) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "sort", "Không sắp xếp được theo trường này");
        }
        return sort.and(Sort.by(Sort.Direction.DESC, "id"));
    }

    public Specification<Transaction> toSpecification(Long userId) {
        return (transaction, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            all.add(cb.equal(transaction.get("userId"), userId));
            if (from != null) {
                all.add(cb.greaterThanOrEqualTo(transaction.get("transactionDate"), from));
            }
            if (to != null) {
                all.add(cb.lessThanOrEqualTo(transaction.get("transactionDate"), to));
            }
            if (!types.isEmpty()) {
                all.add(transaction.get("type").in(types));
            }
            if (walletId != null) {
                all.add(cb.or(cb.equal(transaction.get("walletId"), walletId), cb.equal(transaction.get("toWalletId"), walletId)));
            }
            if (!categoryIds.isEmpty()) {
                all.add(transaction.get("categoryId").in(categoryIds));
            }
            if (minAmount != null) {
                all.add(cb.ge(cb.abs(transaction.<BigDecimal>get("amount")), minAmount));
            }
            if (maxAmount != null) {
                all.add(cb.le(cb.abs(transaction.<BigDecimal>get("amount")), maxAmount));
            }
            if (keyword != null) {
                // %, _ và \ người dùng gõ là ký tự thường, không phải ký tự đại diện
                String pattern = "%" + keyword.toLowerCase(Locale.ROOT).replaceAll("([\\\\%_])", "\\\\$1") + "%";
                all.add(cb.or(cb.like(cb.lower(transaction.get("title")), pattern, '\\'),
                        cb.like(cb.lower(transaction.get("note")), pattern, '\\')));
            }
            return cb.and(all.toArray(Predicate[]::new));
        };
    }
}
