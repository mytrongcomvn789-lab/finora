package vn.finora.ledger.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.finora.ledger.repository.LedgerRepository;

/** Kiểm tra số dư lưu trên ví có khớp sổ cái không. Chỉ báo, không tự sửa, vì lệch nghĩa là có lỗi cần tìm nguyên nhân. */
@Component
public class ReconciliationJob {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationJob.class);

    private final LedgerRepository ledger;

    ReconciliationJob(LedgerRepository ledger) {
        this.ledger = ledger;
    }

    @Scheduled(cron = "0 30 3 * * *", zone = "Asia/Ho_Chi_Minh")
    public void run() {
        List<Long> mismatched = ledger.findMismatchedWalletIds();
        // Không ghi số tiền vào log
        mismatched.forEach(walletId -> log.error("Số dư lệch với sổ cái: walletId={}", walletId));
        log.info("Đối soát sổ cái xong, {} ví bị lệch", mismatched.size());
    }
}
