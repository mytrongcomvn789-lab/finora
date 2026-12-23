package vn.finora.auth.service;

/** Mật khẩu được đặt lại bằng liên kết trong email. */
public record PasswordResetEvent(Long userId) {
}
