package vn.finora.auth.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import vn.finora.common.validation.NewPassword;

public record ChangePasswordRequest(
        @NotEmpty String currentPassword,
        @NotNull @NewPassword String newPassword,
        @NotNull String confirmPassword) {

    /** Không để mật khẩu lọt vào log. */
    @Override
    public String toString() {
        return "ChangePasswordRequest[***]";
    }
}
