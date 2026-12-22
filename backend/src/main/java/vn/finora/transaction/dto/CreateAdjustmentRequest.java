package vn.finora.transaction.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** {@code transactionDate} bỏ trống nghĩa là hôm nay. */
public record CreateAdjustmentRequest(
        @NotNull UUID clientRequestId,
        @NotNull BigDecimal actualBalance,
        LocalDate transactionDate,
        @Size(max = 1000, message = "Tối đa {max} ký tự") String note) {
}
