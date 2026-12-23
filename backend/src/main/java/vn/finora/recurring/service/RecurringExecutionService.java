package vn.finora.recurring.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.web.PageResponse;
import vn.finora.recurring.dto.ConfirmedExecutionResponse;
import vn.finora.recurring.dto.RecurringExecutionResponse;
import vn.finora.recurring.entity.RecurringExecution;
import vn.finora.recurring.entity.RecurringTransaction;
import vn.finora.recurring.repository.RecurringExecutionRepository;
import vn.finora.recurring.repository.RecurringTransactionRepository;
import vn.finora.transaction.dto.TransactionResponse;
import vn.finora.transaction.service.TransactionService;

/** Lịch sử các kỳ, xác nhận và bỏ qua kỳ đang chờ. Thứ tự khoá: quy tắc, rồi kỳ, rồi ví (docs/ARCHITECTURE.md §6.3). */
@Service
public class RecurringExecutionService {

    private final RecurringTransactionRepository rules;
    private final RecurringExecutionRepository executions;
    private final TransactionService transactions;
    private final Clock clock;

    RecurringExecutionService(RecurringTransactionRepository rules, RecurringExecutionRepository executions,
            TransactionService transactions, Clock clock) {
        this.rules = rules;
        this.executions = executions;
        this.transactions = transactions;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<RecurringExecutionResponse> list(Long userId, Long ruleId, int page, int size) {
        if (rules.findByIdAndUserId(ruleId, userId).isEmpty()) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
        Page<RecurringExecution> found = executions
                .findByUserIdAndRecurringTransactionIdOrderByScheduledDateDesc(userId, ruleId, PageRequest.of(page, size));
        Set<Long> existing = transactions.findAll(userId,
                found.stream().map(RecurringExecution::getTransactionId).filter(Objects::nonNull).toList()).keySet();
        return PageResponse.from(found.map(execution -> RecurringExecutionResponse.of(execution,
                execution.getTransactionId() != null && existing.contains(execution.getTransactionId()))));
    }

    /**
     * Tạo giao dịch cho kỳ đang chờ. Lỗi nghiệp vụ (ví đã lưu trữ, ví tiết kiệm bị âm…) thì kỳ vẫn chờ để người dùng xử lý.
     *
     * @param amount số tiền thực tế; null là giữ số tiền của kỳ
     */
    @Transactional
    public ConfirmedExecutionResponse confirm(Long userId, Long ruleId, Long id, BigDecimal amount) {
        RecurringTransaction rule = lockRule(userId, ruleId);
        RecurringExecution execution = lockPending(userId, ruleId, id);
        BigDecimal actual = amount == null ? execution.getAmount() : amount;
        TransactionResponse transaction = transactions.createFromRecurring(userId, ruleId,
                RecurringOccurrenceProcessor.inputOf(rule, actual, execution.getScheduledDate()));
        execution.complete(transaction.id(), actual, clock.instant());
        return new ConfirmedExecutionResponse(RecurringExecutionResponse.of(executions.saveAndFlush(execution), true), transaction);
    }

    @Transactional
    public RecurringExecutionResponse skip(Long userId, Long ruleId, Long id) {
        lockRule(userId, ruleId);
        RecurringExecution execution = lockPending(userId, ruleId, id);
        execution.skip(clock.instant());
        return RecurringExecutionResponse.of(executions.saveAndFlush(execution), false);
    }

    private RecurringTransaction lockRule(Long userId, Long ruleId) {
        return rules.lockForChange(ruleId, userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    private RecurringExecution lockPending(Long userId, Long ruleId, Long id) {
        RecurringExecution execution = executions.lockForChange(id, ruleId, userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (!execution.canBeConfirmed(LocalDate.now(clock))) {
            throw new ApiException(ErrorCode.EXECUTION_NOT_PENDING);
        }
        return execution;
    }
}
