package vn.finora.transaction.service;

import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import vn.finora.category.service.CategoryUsage;
import vn.finora.common.error.ErrorCode;
import vn.finora.transaction.repository.TransactionRepository;

/** Kiểm tra trước các module khác: danh mục đã có giao dịch thì lối thoát duy nhất là lưu trữ. */
@Component
@Order(1)
class TransactionCategoryUsage implements CategoryUsage {

    private final TransactionRepository transactions;

    TransactionCategoryUsage(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    @Override
    public Optional<ErrorCode> find(Long userId, Long categoryId) {
        return transactions.existsInCategory(userId, categoryId) ? Optional.of(ErrorCode.CATEGORY_HAS_TRANSACTIONS) : Optional.empty();
    }
}
