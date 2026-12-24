package vn.finora.common.security;

import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.TimeMeter;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.finora.common.error.RateLimitedException;

/**
 * Giới hạn số lần gọi các API nhạy cảm hoặc tốn tài nguyên (docs/API_SPECIFICATION.md §1.8). Lưu trong bộ nhớ vì chỉ có một
 * instance backend; khởi động lại thì đếm lại từ đầu.
 */
@Service
public class RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RateLimiter.class);
    private static final Duration CLEANUP_INTERVAL = Duration.ofMinutes(10);

    private enum Rule {
        LOGIN_BY_IP(30, Duration.ofHours(1)),
        LOGIN_BY_ACCOUNT(5, Duration.ofMinutes(1)),
        REGISTER_BY_IP(5, Duration.ofHours(1)),
        FORGOT_BY_IP(10, Duration.ofHours(1)),
        FORGOT_BY_EMAIL(3, Duration.ofHours(1)),
        RESET_BY_IP(10, Duration.ofHours(1)),
        CHANGE_PASSWORD_BY_USER(10, Duration.ofHours(1)),
        EXPORT_BY_USER(10, Duration.ofMinutes(1), "Bạn đã xuất quá nhiều file.");

        private final long attempts;
        private final Duration period;
        private final String message;

        Rule(long attempts, Duration period) {
            this(attempts, period, "Bạn đã thử quá nhiều lần.");
        }

        Rule(long attempts, Duration period, String message) {
            this.attempts = attempts;
            this.period = period;
            this.message = message;
        }
    }

    private record Key(Rule rule, String subject) {
    }

    private final ConcurrentMap<Key, Bucket> buckets = new ConcurrentHashMap<>();
    private final AtomicReference<Instant> lastCleanup;
    private final Clock clock;
    private final TimeMeter timeMeter;

    RateLimiter(Clock clock) {
        this.clock = clock;
        this.timeMeter = new ClockTimeMeter(clock);
        this.lastCleanup = new AtomicReference<>(clock.instant());
    }

    /** Kiểm tra theo IP trước, nhờ đó một IP không tạo được vô hạn khoá bằng cách đổi email. */
    public void checkLogin(String clientIp, String email) {
        String network = network(clientIp);
        consume(Rule.LOGIN_BY_IP, network, clientIp);
        // Email thật không dài quá 254 ký tự; cắt bớt để chuỗi gửi bừa không chiếm bộ nhớ
        String account = email.substring(0, Math.min(email.length(), 254));
        consume(Rule.LOGIN_BY_ACCOUNT, network + " " + account, clientIp);
    }

    public void checkRegister(String clientIp) {
        consume(Rule.REGISTER_BY_IP, network(clientIp), clientIp);
    }

    /** Giới hạn theo email tính trên mọi IP, để không ai dùng Finora gửi thư rác vào hộp thư người khác. */
    public void checkForgotPassword(String clientIp, String email) {
        consume(Rule.FORGOT_BY_IP, network(clientIp), clientIp);
        consume(Rule.FORGOT_BY_EMAIL, email, clientIp);
    }

    public void checkResetPassword(String clientIp) {
        consume(Rule.RESET_BY_IP, network(clientIp), clientIp);
    }

    /** Người mượn được máy đang đăng nhập không dò được mật khẩu hiện tại. */
    public void checkChangePassword(String clientIp, long userId) {
        consume(Rule.CHANGE_PASSWORD_BY_USER, Long.toString(userId), clientIp);
    }

    /** Tạo file tốn CPU và bộ nhớ, nên một người bấm liên tục không được làm chậm người khác. */
    public void checkExport(String clientIp, long userId) {
        consume(Rule.EXPORT_BY_USER, Long.toString(userId), clientIp);
    }

    private void consume(Rule rule, String subject, String clientIp) {
        removeUnusedBuckets();
        ConsumptionProbe[] probe = new ConsumptionProbe[1];
        // Trừ lượt ngay trong compute để không trùng lúc với việc dọn khoá cũ
        buckets.compute(new Key(rule, subject), (key, existing) -> {
            Bucket bucket = existing == null ? newBucket(rule) : existing;
            probe[0] = bucket.tryConsumeAndReturnRemaining(1);
            return bucket;
        });
        if (!probe[0].isConsumed()) {
            log.warn("Vượt giới hạn {} từ IP {}", rule, clientIp);
            throw new RateLimitedException(rule.message, Duration.ofNanos(probe[0].getNanosToWaitForRefill()));
        }
    }

    private Bucket newBucket(Rule rule) {
        return Bucket.builder()
                .addLimit(limit -> limit.capacity(rule.attempts).refillGreedy(rule.attempts, rule.period))
                .withCustomTimePrecision(timeMeter)
                .build();
    }

    /** Khoá đã hồi đủ lượt thì không khác gì khoá mới, nên xoá đi để bộ nhớ không tăng mãi. */
    private void removeUnusedBuckets() {
        Instant now = clock.instant();
        Instant last = lastCleanup.get();
        if (now.isBefore(last.plus(CLEANUP_INTERVAL)) || !lastCleanup.compareAndSet(last, now)) {
            return;
        }
        for (Key key : buckets.keySet()) {
            buckets.computeIfPresent(key, (k, bucket) -> bucket.getAvailableTokens() >= k.rule().attempts ? null : bucket);
        }
    }

    int size() {
        return buckets.size();
    }

    /** Một người dùng IPv6 thường có cả dải /64, nên tính chung cả dải; nếu không chỉ cần đổi IP là thoát giới hạn. */
    private static String network(String ip) {
        if (!ip.contains(":")) {
            return ip;
        }
        try {
            byte[] address = InetAddress.getByName(ip).getAddress(); // có dấu ":" nên không bao giờ tra DNS
            return address.length == 16 ? HexFormat.of().formatHex(Arrays.copyOf(address, 8)) : InetAddress.getByAddress(address).getHostAddress();
        } catch (UnknownHostException e) {
            return ip;
        }
    }

    private record ClockTimeMeter(Clock clock) implements TimeMeter {

        @Override
        public long currentTimeNanos() {
            Instant now = clock.instant();
            return now.getEpochSecond() * 1_000_000_000L + now.getNano();
        }

        @Override
        public boolean isWallClockBased() {
            return true;
        }
    }
}
