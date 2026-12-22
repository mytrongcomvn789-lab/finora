package vn.finora.settings.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import vn.finora.user.entity.DateFormat;
import vn.finora.user.entity.NumberFormat;
import vn.finora.user.entity.ThemePreference;

/** Trường chỉ đọc (tiền tệ, ngưỡng ngân sách, nhóm ACCOUNT...) nếu gửi lên thì bị bỏ qua. */
public record UpdateSettingsRequest(
        @NotNull ThemePreference theme,
        @NotNull DateFormat dateFormat,
        @NotNull NumberFormat numberFormat,
        Long defaultWalletId,
        @NotNull @Valid Notifications notifications) {

    public record Notifications(
            @JsonProperty("BUDGET") @NotNull Boolean budget,
            @JsonProperty("GOAL") @NotNull Boolean goal,
            @JsonProperty("RECURRING") @NotNull Boolean recurring) {
    }
}
