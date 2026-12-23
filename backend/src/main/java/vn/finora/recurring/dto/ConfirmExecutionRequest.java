package vn.finora.recurring.dto;

import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/** @param amount số tiền thực tế; null là giữ số tiền của kỳ */
public record ConfirmExecutionRequest(@Positive BigDecimal amount) {
}
