package vn.finora.recurring.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.finora.recurring.repository.RecurringExecutionRepository;

/** Mỗi giờ xử lý mọi kỳ đã đến hạn, kể cả kỳ bị lỡ lúc hệ thống ngừng hoạt động (docs/ARCHITECTURE.md §7). */
@Component
public class RecurringScheduler {

    private static final Logger log = LoggerFactory.getLogger(RecurringScheduler.class);

    private final RecurringOccurrenceProcessor processor;
    private final RecurringExecutionRepository executions;
    private final Clock clock;

    RecurringScheduler(RecurringOccurrenceProcessor processor, RecurringExecutionRepository executions, Clock clock) {
        this.processor = processor;
        this.executions = executions;
        this.clock = clock;
    }

    /** Không đặt {@code @Transactional} ở đây: mỗi kỳ là một transaction riêng. */
    @Scheduled(cron = "${finora.recurring.cron}", zone = "Asia/Ho_Chi_Minh")
    public void run() {
        LocalDate today = LocalDate.now(clock);
        int expired = executions.expirePending(today, clock.instant());
        Set<Long> broken = new HashSet<>();
        int processed = 0;
        while (processor.processNext(today, broken)) {
            processed++;
        }
        if (expired + processed > 0) {
            log.info("Giao dịch định kỳ: {} kỳ chờ hết hạn, {} kỳ đến hạn, {} quy tắc lỗi", expired, processed, broken.size());
        }
    }
}
