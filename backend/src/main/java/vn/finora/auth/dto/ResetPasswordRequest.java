package vn.finora.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import vn.finora.common.validation.NewPassword;

public record ResetPasswordRequest(@NotBlank String token, @NotNull @NewPassword String newPassword, @NotNull String confirmPassword) {

    /** Không để mật khẩu và token lọt vào log. */
    @Override
    public String toString() {
        return "ResetPasswordRequest[***]";
    }
}
