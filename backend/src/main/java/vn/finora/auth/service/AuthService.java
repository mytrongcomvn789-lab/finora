package vn.finora.auth.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import vn.finora.auth.dto.ChangePasswordRequest;
import vn.finora.auth.dto.LoginRequest;
import vn.finora.auth.dto.RegisterRequest;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.error.FieldProblem;
import vn.finora.common.validation.NewPassword;
import vn.finora.user.entity.User;
import vn.finora.user.repository.UserRepository;
import vn.finora.user.service.UserService;

/** Không mở transaction ở đây: BCrypt mất vài trăm mili giây, không nên giữ kết nối database trong lúc đó. */
@Service
public class AuthService {

    private final UserRepository users;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final String unknownUserHash;

    AuthService(UserRepository users, UserService userService, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.unknownUserHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public User register(RegisterRequest request) {
        requireConfirmed(request.password(), request.confirmPassword());
        if (users.existsByEmail(request.email())) {
            throw new ApiException(ErrorCode.EMAIL_ALREADY_USED);
        }
        // Hai request cùng email chạy song song: unique uq_users_email chặn và cũng trả EMAIL_ALREADY_USED
        return userService.create(request.fullName(), request.email(), passwordEncoder.encode(request.password()));
    }

    static void requireConfirmed(String password, String confirmPassword) {
        if (!password.equals(confirmPassword)) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "Vui lòng kiểm tra lại dữ liệu đã nhập.", List.of(
                    new FieldProblem("confirmPassword", "PASSWORD_CONFIRMATION_MISMATCH", "Mật khẩu xác nhận không khớp")));
        }
    }

    /** Email không tồn tại vẫn chạy BCrypt, để thời gian phản hồi không cho biết email đã đăng ký hay chưa. */
    public User authenticate(LoginRequest request) {
        Optional<User> user = users.findByEmail(request.email());
        boolean valid = matches(request.password(), user.map(User::getPasswordHash).orElse(unknownUserHash));
        return user.filter(found -> valid).orElseThrow(() -> new ApiException(ErrorCode.INVALID_CREDENTIALS));
    }

    public void changePassword(Long userId, String currentSessionId, ChangePasswordRequest request) {
        requireConfirmed(request.newPassword(), request.confirmPassword());
        if (request.newPassword().equals(request.currentPassword())) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "Vui lòng kiểm tra lại dữ liệu đã nhập.", List.of(
                    new FieldProblem("newPassword", "PASSWORD_UNCHANGED", "Mật khẩu mới phải khác mật khẩu hiện tại")));
        }
        String currentHash = currentUser(userId).getPasswordHash();
        if (!matches(request.currentPassword(), currentHash)
                || !userService.changePassword(userId, currentHash, passwordEncoder.encode(request.newPassword()), currentSessionId)) {
            throw new ApiException(ErrorCode.CURRENT_PASSWORD_INCORRECT);
        }
    }

    /** BCrypt bỏ qua phần sau byte thứ 72, nên mật khẩu đúng kèm ký tự thừa vẫn khớp nếu không chặn thêm độ dài. */
    private boolean matches(String password, String hash) {
        return passwordEncoder.matches(password, hash) && NewPassword.Validator.fitsBcrypt(password);
    }

    public User currentUser(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("user of this session no longer exists"));
    }
}
