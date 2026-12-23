package vn.finora.transaction.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.finora.transaction.repository.TransactionRepository;

/** Xoá vĩnh viễn giao dịch đã xoá mềm quá 30 ngày. Chúng đã được gỡ khỏi sổ cái nên số dư không đổi. */
@Component
public class PurgeDeletedTransactionsJob {

    private static final Logger log = LoggerFactory.getLogger(PurgeDeletedTransactionsJob.class);
    private static final Duration RETENTION = Duration.ofDays(30);
    private static final int BATCH_SIZE = 500;

    private final TransactionRepository transactions;
    private final Clock clock;

    PurgeDeletedTransactionsJob(TransactionRepository transactions, Clock clock) {
        this.transactions = transactions;
        this.clock = clock;
    }

    /** Không đặt {@code @Transactional} ở đây: mỗi lô tự commit để không giữ khoá lâu. */
    @Scheduled(cron = "0 0 3 * * *", zone = "Asia/Ho_Chi_Minh")
    public void run() {
        Instant cutoff = clock.instant().minus(RETENTION);
        int total = 0;
        int purged;
        do {
            purged = transactions.purgeDeletedBefore(cutoff, BATCH_SIZE);
            total += purged;
        } while (purged >= BATCH_SIZE);
        log.info("Đã xoá vĩnh viễn {} giao dịch xoá quá 30 ngày", total);
    }
}
