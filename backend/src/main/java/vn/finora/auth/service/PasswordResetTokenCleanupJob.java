package vn.finora.auth.service;

import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.auth.repository.PasswordResetTokenRepository;

/** Giữ token thêm 7 ngày sau khi hết hạn để tra cứu khi có sự cố, rồi xoá. */
@Component
public class PasswordResetTokenCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetTokenCleanupJob.class);
    private static final Duration RETENTION = Duration.ofDays(7);

    private final PasswordResetTokenRepository tokens;
    private final Clock clock;

    PasswordResetTokenCleanupJob(PasswordResetTokenRepository tokens, Clock clock) {
        this.tokens = tokens;
        this.clock = clock;
    }

    @Scheduled(cron = "0 15 3 * * *", zone = "Asia/Ho_Chi_Minh")
    @Transactional
    public void run() {
        log.info("Đã xoá {} token đặt lại mật khẩu cũ", tokens.deleteExpiredBefore(clock.instant().minus(RETENTION)));
    }
}
