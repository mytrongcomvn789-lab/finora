package vn.finora.budget.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import vn.finora.budget.entity.BudgetPeriod;
import vn.finora.common.validation.Texts;

public record UpdateBudgetRequest(
        @NotNull Long version,
        @NotBlank @Size(max = 100, message = "Tối đa {max} ký tự") String name,
        Long categoryId,
        @NotNull @Positive BigDecimal amount,
        @NotNull BudgetPeriod period,
        @NotNull LocalDate startDate,
        LocalDate endDate) implements BudgetDetails {

    public UpdateBudgetRequest {
        name = Texts.blankToNull(name);
    }
}
