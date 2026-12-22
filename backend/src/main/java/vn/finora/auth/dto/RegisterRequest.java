package vn.finora.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import vn.finora.common.validation.EmailAddress;
import vn.finora.common.validation.EmailNormalizer;
import vn.finora.common.validation.FullName;
import vn.finora.common.validation.NewPassword;

public record RegisterRequest(
        @FullName String fullName,
        @NotBlank @EmailAddress String email,
        @NotNull @NewPassword String password,
        @NotNull String confirmPassword) {

    public RegisterRequest {
        fullName = fullName == null ? null : fullName.strip();
        email = EmailNormalizer.normalize(email);
    }

    /** Không để mật khẩu lọt vào log. */
    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + "]";
    }
}
