package vn.finora.savings.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import vn.finora.common.validation.Texts;
import vn.finora.savings.entity.GoalStatus;

/** @param status null là giữ nguyên; IN_PROGRESS để mở lại, CANCELLED để huỷ */
public record UpdateSavingsGoalRequest(
        @NotBlank @Size(max = 100, message = "Tối đa {max} ký tự") String name,
        @Size(max = 500, message = "Tối đa {max} ký tự") String description,
        @NotNull @Positive BigDecimal targetAmount,
        @NotNull LocalDate startDate,
        LocalDate targetDate,
        GoalStatus status,
        @NotNull Long version) implements GoalDetails {

    public UpdateSavingsGoalRequest {
        name = Texts.blankToNull(name);
        description = Texts.blankToNull(description);
    }
}
