package vn.finora.auth.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.auth.dto.CurrentUserResponse;
import vn.finora.auth.dto.LoginRequest;
import vn.finora.auth.dto.RegisterRequest;
import vn.finora.auth.service.AuthRateLimiter;
import vn.finora.auth.service.AuthService;
import vn.finora.auth.service.SessionLogin;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.common.security.ClientIpResolver;
import vn.finora.user.entity.User;

/** Đăng xuất ({@code POST /auth/logout}) do Spring Security xử lý, khai báo trong SecurityConfig. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final SessionLogin sessionLogin;
    private final AuthRateLimiter rateLimiter;
    private final ClientIpResolver clientIps;

    AuthController(AuthService authService, SessionLogin sessionLogin, AuthRateLimiter rateLimiter, ClientIpResolver clientIps) {
        this.authService = authService;
        this.sessionLogin = sessionLogin;
        this.rateLimiter = rateLimiter;
        this.clientIps = clientIps;
    }

    /** Cookie XSRF-TOKEN do filter CSRF đặt; endpoint này chỉ để client chủ động lấy trước lần ghi đầu tiên. */
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void csrf() {
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    CurrentUserResponse register(@Valid @RequestBody RegisterRequest body, HttpServletRequest request, HttpServletResponse response) {
        rateLimiter.checkRegister(clientIps.resolve(request));
        return openSession(authService.register(body), request, response);
    }

    @PostMapping("/login")
    CurrentUserResponse login(@Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        rateLimiter.checkLogin(clientIps.resolve(request), body.email());
        return openSession(authService.authenticate(body), request, response);
    }

    @GetMapping("/me")
    CurrentUserResponse me(@AuthenticatedUserId Long userId) {
        return CurrentUserResponse.of(authService.currentUser(userId));
    }

    private CurrentUserResponse openSession(User user, HttpServletRequest request, HttpServletResponse response) {
        sessionLogin.login(user.getId(), request, response);
        return CurrentUserResponse.of(user);
    }
}
