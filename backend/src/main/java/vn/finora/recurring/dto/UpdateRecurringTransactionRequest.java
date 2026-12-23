package vn.finora.recurring.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import vn.finora.common.validation.Texts;
import vn.finora.recurring.entity.RecurringFrequency;
import vn.finora.recurring.entity.RecurringMode;
import vn.finora.recurring.entity.RecurringTransactionType;

public record UpdateRecurringTransactionRequest(
        @NotBlank @Size(max = 100, message = "Tối đa {max} ký tự") String name,
        @NotNull RecurringTransactionType type,
        @NotNull @Positive BigDecimal amount,
        @NotNull Long walletId,
        Long toWalletId,
        Long categoryId,
        @Size(max = 1000, message = "Tối đa {max} ký tự") String note,
        @NotNull RecurringFrequency frequency,
        @NotNull RecurringMode mode,
        @NotNull LocalDate startDate,
        LocalDate endDate,
        @NotNull Long version) implements RecurringDetails {

    public UpdateRecurringTransactionRequest {
        name = Texts.blankToNull(name);
        note = Texts.blankToNull(note);
    }
}
