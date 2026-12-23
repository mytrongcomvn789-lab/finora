package vn.finora.transaction.service;

/**
 * Một khoản chi vừa được tạo, sửa hoặc khôi phục.
 *
 * @param before trước khi sửa, có thể là loại giao dịch khác; null khi tạo mới hoặc khôi phục
 */
public record ExpenseRecordedEvent(Long userId, TransactionSnapshot before, TransactionSnapshot after) {
}
