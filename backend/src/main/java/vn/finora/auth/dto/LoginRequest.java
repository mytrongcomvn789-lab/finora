package vn.finora.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import vn.finora.common.validation.EmailNormalizer;

/** Không kiểm tra định dạng email hay độ dài mật khẩu: nhập sai thì cũng là "Email hoặc mật khẩu không đúng". */
public record LoginRequest(@NotBlank String email, @NotEmpty String password) {

    public LoginRequest {
        email = EmailNormalizer.normalize(email);
    }

    /** Không để mật khẩu lọt vào log. */
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]";
    }
}
