package vn.finora.auth.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.auth.dto.ChangePasswordRequest;
import vn.finora.auth.service.AuthRateLimiter;
import vn.finora.auth.service.AuthService;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.common.security.ClientIpResolver;

@RestController
public class PasswordController {

    private final AuthService authService;
    private final AuthRateLimiter rateLimiter;
    private final ClientIpResolver clientIps;

    PasswordController(AuthService authService, AuthRateLimiter rateLimiter, ClientIpResolver clientIps) {
        this.authService = authService;
        this.rateLimiter = rateLimiter;
        this.clientIps = clientIps;
    }

    /** Phiên đang dùng được giữ lại, các thiết bị khác phải đăng nhập lại. */
    @PutMapping("/api/v1/users/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void change(@AuthenticatedUserId Long userId, @Valid @RequestBody ChangePasswordRequest body, HttpSession session,
            HttpServletRequest request) {
        rateLimiter.checkChangePassword(clientIps.resolve(request), userId);
        authService.changePassword(userId, session.getId(), body);
    }
}
