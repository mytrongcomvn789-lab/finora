package vn.finora.transaction.service;

/** Điểm nối cho module khác (tiết kiệm) khi giao dịch thay đổi, để module giao dịch không phụ thuộc ngược lại. */
public interface TransactionLifecycleHook {

    /**
     * Chạy đồng bộ, trong cùng transaction, sau khi sổ cái đã cập nhật và khi các ví liên quan còn bị khoá.
     *
     * @param before null khi tạo mới hoặc khôi phục
     * @param after  null khi xoá
     */
    void afterChange(Long userId, Long transactionId, TransactionSnapshot before, TransactionSnapshot after);
}
