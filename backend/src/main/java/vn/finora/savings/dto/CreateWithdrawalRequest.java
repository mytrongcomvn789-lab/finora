package vn.finora.savings.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateWithdrawalRequest(
        @NotNull UUID clientRequestId,
        @NotNull Long destinationWalletId,
        @NotNull @Positive BigDecimal amount,
        @NotNull LocalDate contributionDate,
        @Size(max = 1000, message = "Tối đa {max} ký tự") String note) {
}
