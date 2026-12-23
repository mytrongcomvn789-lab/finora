package vn.finora.user.service;

/** Người dùng đổi mật khẩu khi đang đăng nhập. */
public record PasswordChangedEvent(Long userId) {
}
