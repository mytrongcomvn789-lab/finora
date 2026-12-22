package vn.finora.spike;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.auth.service.SessionLogin;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.common.security.ClientIpResolver;

/**
 * ĐĂNG NHẬP GIẢ để thử session, CSRF và IP client từ đầu tới cuối (G1-8, G1-9). Không kiểm tra mật khẩu nên
 * chỉ bật bằng profile {@code spike}. Xoá cả package này khi có đăng nhập thật (G2-3).
 */
@RestController
@RequestMapping("/api/v1/spike")
@Profile("spike")
public class SpikeController {

    record LoginRequest(@NotNull @Positive Long userId) {
    }

    record SessionInfo(Long userId, String clientIp, boolean viaTrustedProxy) {
    }

    private final SessionLogin sessionLogin;
    private final ClientIpResolver clientIps;

    SpikeController(SessionLogin sessionLogin, ClientIpResolver clientIps) {
        this.sessionLogin = sessionLogin;
        this.clientIps = clientIps;
    }

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void login(@Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        sessionLogin.login(body.userId(), request, response);
    }

    @GetMapping("/me")
    SessionInfo me(@AuthenticatedUserId Long userId, HttpServletRequest request) {
        return new SessionInfo(userId, clientIps.resolve(request), clientIps.isFromTrustedProxy(request));
    }
}
