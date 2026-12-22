package vn.finora.transaction.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import vn.finora.transaction.entity.TransactionType;

/** Phần nội dung giao dịch mà người dùng nhập, dùng chung cho tạo và sửa. */
public record TransactionInput(TransactionType type, Long walletId, Long toWalletId, Long categoryId, BigDecimal amount,
        String title, String note, LocalDate transactionDate) {

    public TransactionInput {
        title = blankToNull(title);
        note = blankToNull(note);
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
