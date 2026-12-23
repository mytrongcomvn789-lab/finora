package vn.finora.savings.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import vn.finora.common.validation.Texts;

/**
 * @param walletId      ví tiết kiệm có sẵn; null thì tạo ví mới
 * @param newWalletName tên ví mới, chỉ dùng khi không có {@code walletId}; null thì lấy tên mục tiêu
 */
public record CreateSavingsGoalRequest(
        @NotBlank @Size(max = 100, message = "Tối đa {max} ký tự") String name,
        @Size(max = 500, message = "Tối đa {max} ký tự") String description,
        @NotNull @Positive BigDecimal targetAmount,
        @NotNull LocalDate startDate,
        LocalDate targetDate,
        Long walletId,
        @Size(max = 100, message = "Tối đa {max} ký tự") String newWalletName) implements GoalDetails {

    public CreateSavingsGoalRequest {
        name = Texts.blankToNull(name);
        description = Texts.blankToNull(description);
        newWalletName = Texts.blankToNull(newWalletName);
    }
}
