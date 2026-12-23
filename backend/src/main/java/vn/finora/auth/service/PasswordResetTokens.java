package vn.finora.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.auth.entity.PasswordResetToken;
import vn.finora.auth.repository.PasswordResetTokenRepository;
import vn.finora.common.security.UserSessions;
import vn.finora.user.entity.User;
import vn.finora.user.repository.UserRepository;

/**
 * Phần chạy trong transaction của việc đặt lại mật khẩu. Luôn khoá người dùng trước rồi mới đụng tới token, nên
 * hai request cùng lúc không tạo ra hai liên kết còn hiệu lực hay dùng một liên kết hai lần.
 */
@Service
public class PasswordResetTokens {

    static final Duration VALIDITY = Duration.ofMinutes(30);
    private static final int TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();
    private final UserRepository users;
    private final PasswordResetTokenRepository tokens;
    private final UserSessions sessions;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    PasswordResetTokens(UserRepository users, PasswordResetTokenRepository tokens, UserSessions sessions,
            ApplicationEventPublisher events, Clock clock) {
        this.users = users;
        this.tokens = tokens;
        this.sessions = sessions;
        this.events = events;
        this.clock = clock;
    }

    /** Trả về token gốc để đặt vào email; database chỉ giữ bản hash. Rỗng nếu email chưa đăng ký. */
    @Transactional
    public Optional<String> issue(String email, String clientIp) {
        return users.lockByEmail(email).map(user -> {
            Instant now = clock.instant();
            tokens.invalidateAll(user.getId(), now);
            byte[] bytes = new byte[TOKEN_BYTES];
            random.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            tokens.save(new PasswordResetToken(user.getId(), hash(token), now.plus(VALIDITY), clientIp));
            return token;
        });
    }

    @Transactional(readOnly = true)
    public boolean isUsable(String token) {
        String hash = hash(token);
        return tokens.findUserId(hash)
                .flatMap(userId -> tokens.findByTokenHashAndUserId(hash, userId))
                .filter(found -> found.isUsableAt(clock.instant()))
                .isPresent();
    }

    /** Đổi mật khẩu, dùng hết token và huỷ mọi phiên: có đủ cả ba hoặc không có gì. */
    @Transactional
    public boolean redeem(String token, String newPasswordHash) {
        String hash = hash(token);
        Optional<User> owner = tokens.findUserId(hash).flatMap(users::lockById);
        if (owner.isEmpty()) {
            return false;
        }
        User user = owner.get();
        Instant now = clock.instant();
        // Đọc token sau khi đã khoá người dùng, để thấy kết quả của request vừa xong trước đó
        Optional<PasswordResetToken> usable = tokens.findByTokenHashAndUserId(hash, user.getId()).filter(found -> found.isUsableAt(now));
        if (usable.isEmpty()) {
            return false;
        }
        usable.get().markUsed(now);
        user.changePassword(newPasswordHash, now);
        sessions.deleteAll(user.getId());
        events.publishEvent(new PasswordResetEvent(user.getId()));
        return true;
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
