package vn.finora.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.finora.common.error.RateLimitedException;
import vn.finora.support.MutableClock;

class RateLimiterTest {

    private static final String IP = "203.0.113.5";

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-22T03:00:00Z"));
    private final RateLimiter limiter = new RateLimiter(clock);

    private void login(int times, String ip, String email) {
        for (int i = 0; i < times; i++) {
            limiter.checkLogin(ip, email);
        }
    }

    @Test
    void sixthLoginInAMinuteWaitsForTheNextSlot() {
        login(5, IP, "a@example.com");
        assertThatThrownBy(() -> limiter.checkLogin(IP, "a@example.com"))
                .isInstanceOfSatisfying(RateLimitedException.class, ex -> assertThat(ex.retryAfterSeconds()).isEqualTo(12))
                .hasMessageContaining("12 giây");
        assertThatCode(() -> limiter.checkLogin(IP, "b@example.com")).doesNotThrowAnyException();
        assertThatCode(() -> limiter.checkLogin("203.0.113.6", "a@example.com")).doesNotThrowAnyException();
        clock.advance(Duration.ofSeconds(12));
        assertThatCode(() -> limiter.checkLogin(IP, "a@example.com")).doesNotThrowAnyException();
    }

    @Test
    void changingEmailStillHitsTheLimitPerIp() {
        for (int i = 0; i < 30; i++) {
            limiter.checkLogin(IP, i + "@example.com");
        }
        assertThatThrownBy(() -> limiter.checkLogin(IP, "moi@example.com")).hasMessageContaining("2 phút");
    }

    @Test
    void registerAllowsFivePerHourWithoutUsingLoginAttempts() {
        for (int i = 0; i < 5; i++) {
            limiter.checkRegister(IP);
        }
        assertThatThrownBy(() -> limiter.checkRegister(IP)).isInstanceOf(RateLimitedException.class);
        assertThatCode(() -> limiter.checkLogin(IP, "a@example.com")).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({
            "2001:db8:1:2::1, 2001:db8:1:2:ffff::9, true",
            "2001:db8:1:2::1, 2001:db8:1:3::1, false",
            "::ffff:203.0.113.5, 203.0.113.5, true",
            "khong:hop:le, 203.0.113.5, false"})
    void ipv6AddressesInTheSameNetworkShareTheLimit(String first, String second, boolean shared) {
        for (int i = 0; i < 5; i++) {
            limiter.checkRegister(first);
        }
        if (shared) {
            assertThatThrownBy(() -> limiter.checkRegister(second)).isInstanceOf(RateLimitedException.class);
        } else {
            assertThatCode(() -> limiter.checkRegister(second)).doesNotThrowAnyException();
        }
    }

    @Test
    void parallelAttemptsNeverExceedTheLimit() {
        AtomicInteger allowed = new AtomicInteger();
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < 200; i++) {
                executor.submit(() -> {
                    limiter.checkRegister(IP);
                    allowed.incrementAndGet();
                });
            }
        }
        assertThat(allowed).hasValue(5);
    }

    @Test
    void forgetsKeysOnlyAfterTheyFullyRecover() {
        login(5, IP, "a@example.com");
        assertThat(limiter.size()).isEqualTo(2);
        clock.advance(Duration.ofMinutes(10)); // khoá theo email (1 phút) đã hồi đủ; khoá theo IP cũng hồi đủ 5 lượt
        limiter.checkRegister("203.0.113.9");
        assertThat(limiter.size()).isEqualTo(1);
        for (int i = 0; i < 4; i++) {
            limiter.checkRegister("203.0.113.9");
        }
        clock.advance(Duration.ofMinutes(10)); // mỗi 12 phút mới hồi một lượt đăng ký
        assertThatThrownBy(() -> limiter.checkRegister("203.0.113.9")).isInstanceOf(RateLimitedException.class);
    }

    @Test
    void eachUserMayExportTenFilesPerMinute() {
        for (int i = 0; i < 10; i++) {
            limiter.checkExport(IP, 1);
        }
        assertThatThrownBy(() -> limiter.checkExport("203.0.113.6", 1)).isInstanceOf(RateLimitedException.class)
                .hasMessage("Bạn đã xuất quá nhiều file. Vui lòng thử lại sau 6 giây.");
        assertThatCode(() -> limiter.checkExport(IP, 2)).doesNotThrowAnyException();
        clock.advance(Duration.ofSeconds(6));
        assertThatCode(() -> limiter.checkExport(IP, 1)).doesNotThrowAnyException();
    }
}
