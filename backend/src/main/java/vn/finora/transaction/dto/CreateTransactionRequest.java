package vn.finora.transaction.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import vn.finora.transaction.entity.TransactionType;

public record CreateTransactionRequest(
        @NotNull UUID clientRequestId,
        @NotNull TransactionType type,
        @NotNull Long walletId,
        Long toWalletId,
        Long categoryId,
        @NotNull BigDecimal amount,
        @Size(max = 100, message = "Tối đa {max} ký tự") String title,
        @Size(max = 1000, message = "Tối đa {max} ký tự") String note,
        @NotNull LocalDate transactionDate) {

    public TransactionInput toInput() {
        return new TransactionInput(type, walletId, toWalletId, categoryId, amount, title, note, transactionDate);
    }
}
