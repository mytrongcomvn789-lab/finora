package vn.finora.transaction.service;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import vn.finora.ledger.repository.LockedWallet;
import vn.finora.ledger.service.LedgerService;
import vn.finora.transaction.entity.Transaction;
import vn.finora.transaction.entity.TransactionType;

/** Ghi ảnh hưởng của một thay đổi giao dịch vào sổ cái, gọi các hook rồi phát event cho việc làm sau khi commit. */
@Component
class TransactionRecorder {

    private final LedgerService ledger;
    private final ObjectProvider<TransactionLifecycleHook> hooks;
    private final ApplicationEventPublisher events;

    TransactionRecorder(LedgerService ledger, ObjectProvider<TransactionLifecycleHook> hooks, ApplicationEventPublisher events) {
        this.ledger = ledger;
        this.hooks = hooks;
        this.events = events;
    }

    /**
     * @param before null khi tạo mới hoặc khôi phục
     * @param after  null khi xoá
     */
    void record(Long userId, Transaction transaction, TransactionSnapshot before, TransactionSnapshot after,
            Map<Long, LockedWallet> locked) {
        ledger.replaceEntries(userId, transaction.getId(), transaction.getTransactionDate(),
                after == null ? List.of() : after.postings(), locked);
        hooks.orderedStream().forEach(hook -> hook.afterChange(userId, transaction.getId(), before, after));
        if (after != null && after.type() == TransactionType.EXPENSE) {
            events.publishEvent(new ExpenseRecordedEvent(userId, before, after));
        }
    }
}
