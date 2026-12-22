package vn.finora.auth.dto;

import jakarta.validation.constraints.NotBlank;
import vn.finora.common.validation.EmailAddress;
import vn.finora.common.validation.EmailNormalizer;

public record ForgotPasswordRequest(@NotBlank @EmailAddress String email) {

    public ForgotPasswordRequest {
        email = EmailNormalizer.normalize(email);
    }
}
