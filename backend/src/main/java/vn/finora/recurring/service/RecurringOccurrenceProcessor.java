package vn.finora.recurring.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.finora.common.error.ApiException;
import vn.finora.recurring.entity.RecurringExecution;
import vn.finora.recurring.entity.RecurringMode;
import vn.finora.recurring.entity.RecurringStatus;
import vn.finora.recurring.entity.RecurringTransaction;
import vn.finora.recurring.repository.RecurringExecutionRepository;
import vn.finora.recurring.repository.RecurringTransactionRepository;
import vn.finora.transaction.dto.TransactionInput;
import vn.finora.transaction.entity.TransactionType;
import vn.finora.transaction.service.TransactionService;

/**
 * Xử lý từng kỳ đến hạn, mỗi kỳ một transaction, nên lỗi ở một kỳ không ảnh hưởng kỳ khác (docs/ARCHITECTURE.md §7.3).
 * Quy tắc luôn được khoá trước khi ghi kết quả của kỳ, và mỗi kỳ chỉ có một bản ghi kết quả: chạy lại hay chạy song song
 * đều không tạo trùng.
 */
@Component
class RecurringOccurrenceProcessor {

    private static final Logger log = LoggerFactory.getLogger(RecurringOccurrenceProcessor.class);

    private final RecurringTransactionRepository rules;
    private final RecurringExecutionRepository executions;
    private final TransactionService transactions;
    private final TransactionTemplate inTransaction;
    private final Clock clock;

    RecurringOccurrenceProcessor(RecurringTransactionRepository rules, RecurringExecutionRepository executions,
            TransactionService transactions, PlatformTransactionManager transactionManager, Clock clock) {
        this.rules = rules;
        this.executions = executions;
        this.transactions = transactions;
        this.inTransaction = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    private record Occurrence(Long userId, Long ruleId, LocalDate date) {
    }

    /**
     * Xử lý một kỳ đến hạn sớm nhất.
     *
     * @param broken quy tắc gặp lỗi bất ngờ trong lượt chạy này; được bổ sung khi có lỗi để không bị chọn lại mãi
     * @return false khi không còn kỳ nào để xử lý
     */
    boolean processNext(LocalDate today, Set<Long> broken) {
        AtomicReference<Occurrence> picked = new AtomicReference<>();
        try {
            return Boolean.TRUE.equals(inTransaction.execute(status -> {
                Optional<RecurringTransaction> due = rules.lockNextDue(today, broken.toArray(Long[]::new));
                due.ifPresent(rule -> {
                    picked.set(new Occurrence(rule.getUserId(), rule.getId(), rule.getNextRunDate()));
                    record(rule, execution -> run(rule, execution, today));
                });
                return due.isPresent();
            }));
        } catch (RuntimeException e) {
            Occurrence occurrence = picked.get();
            if (occurrence == null) {
                throw e;
            }
            if (!(e instanceof ApiException problem) || !recordFailure(occurrence, problem)) {
                log.error("Không xử lý được kỳ {} của quy tắc định kỳ {}; lượt sau thử lại", occurrence.date(), occurrence.ruleId(), e);
                broken.add(occurrence.ruleId());
            }
            return true;
        }
    }

    /** Ghi kết quả của kỳ kế tiếp rồi chuyển quy tắc sang kỳ sau. Quy tắc phải đang được khoá. */
    private void record(RecurringTransaction rule, Consumer<RecurringExecution> outcome) {
        if (!executions.existsByUserIdAndRecurringTransactionIdAndScheduledDate(rule.getUserId(), rule.getId(), rule.getNextRunDate())) {
            RecurringExecution execution = new RecurringExecution(rule);
            outcome.accept(execution);
            executions.save(execution);
        }
        rule.advance();
        rules.saveAndFlush(rule);
    }

    private void run(RecurringTransaction rule, RecurringExecution execution, LocalDate today) {
        LocalDate date = execution.getScheduledDate();
        TransactionInput input = inputOf(rule, rule.getAmount(), date);
        if (rule.getMode() == RecurringMode.AUTO) {
            Long transactionId = transactions.createFromRecurring(rule.getUserId(), rule.getId(), input).id();
            execution.complete(transactionId, rule.getAmount(), clock.instant());
            return;
        }
        // Ví hoặc danh mục đã lưu trữ thì kỳ thất bại ngay, không hỏi người dùng xác nhận một khoản không ghi được
        transactions.requireUsable(rule.getUserId(), input);
        LocalDate expiresOn = rule.expiryOf(date);
        if (expiresOn.isAfter(today)) {
            execution.awaitConfirmation(expiresOn);
        } else {
            execution.expire(expiresOn, clock.instant());
        }
    }

    /**
     * Transaction của kỳ đã rollback nên ghi lỗi bằng transaction mới.
     *
     * @return false nếu cả việc ghi lỗi cũng thất bại
     */
    private boolean recordFailure(Occurrence occurrence, ApiException problem) {
        try {
            inTransaction.executeWithoutResult(status -> rules.lockForChange(occurrence.ruleId(), occurrence.userId())
                    // Người dùng có thể vừa sửa hoặc tạm dừng quy tắc giữa hai transaction
                    .filter(rule -> rule.getStatus() == RecurringStatus.ACTIVE && occurrence.date().equals(rule.getNextRunDate()))
                    .ifPresent(rule -> record(rule, execution -> execution.fail(problem.getMessage(), clock.instant()))));
            return true;
        } catch (RuntimeException e) {
            problem.addSuppressed(e);
            return false;
        }
    }

    static TransactionInput inputOf(RecurringTransaction rule, BigDecimal amount, LocalDate date) {
        return new TransactionInput(TransactionType.valueOf(rule.getType().name()), rule.getWalletId(), rule.getToWalletId(),
                rule.getCategoryId(), amount, rule.getName(), rule.getNote(), date);
    }
}
