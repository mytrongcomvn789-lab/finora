package vn.finora.transaction.service;

import vn.finora.transaction.dto.TransactionResponse;

/** {@code replayed}: yêu cầu gửi lặp, trả lại giao dịch đã tạo trước đó. */
public record CreatedTransaction(TransactionResponse transaction, boolean replayed) {
}
