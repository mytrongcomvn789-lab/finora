package vn.finora.auth.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import vn.finora.auth.dto.ResetPasswordRequest;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.config.AsyncConfig;

/** Không mở transaction ở đây: gửi mail và BCrypt đều chậm, không nên giữ kết nối database trong lúc đó. */
@Service
public class PasswordResetService {

    private final PasswordResetTokens tokens;
    private final PasswordResetMail mail;
    private final PasswordEncoder passwordEncoder;

    PasswordResetService(PasswordResetTokens tokens, PasswordResetMail mail, PasswordEncoder passwordEncoder) {
        this.tokens = tokens;
        this.mail = mail;
        this.passwordEncoder = passwordEncoder;
    }

    /** Chạy ở luồng nền, nhờ đó thời gian phản hồi không cho biết email đã đăng ký hay chưa. */
    @Async(AsyncConfig.MAIL_EXECUTOR)
    public void sendLink(String email, String clientIp) {
        tokens.issue(email, clientIp).ifPresent(token -> mail.send(email, token));
    }

    public void reset(ResetPasswordRequest request) {
        AuthService.requireConfirmed(request.newPassword(), request.confirmPassword());
        // Kiểm tra trước để token bừa không tốn một lần BCrypt; redeem kiểm tra lại trong transaction
        if (!tokens.isUsable(request.token()) || !tokens.redeem(request.token(), passwordEncoder.encode(request.newPassword()))) {
            throw new ApiException(ErrorCode.INVALID_RESET_TOKEN);
        }
    }
}
