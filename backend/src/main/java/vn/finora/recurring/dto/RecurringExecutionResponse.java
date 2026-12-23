package vn.finora.recurring.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import vn.finora.common.time.AppClock;
import vn.finora.recurring.entity.ExecutionStatus;
import vn.finora.recurring.entity.RecurringExecution;

/** @param transactionId null khi kỳ không tạo giao dịch, hoặc giao dịch đó đã bị xoá */
public record RecurringExecutionResponse(Long id, LocalDate scheduledDate, ExecutionStatus status, BigDecimal amount,
        Long transactionId, String failureReason, LocalDate expiresOn, OffsetDateTime processedAt) {

    public static RecurringExecutionResponse of(RecurringExecution execution, boolean transactionExists) {
        return new RecurringExecutionResponse(execution.getId(), execution.getScheduledDate(), execution.getStatus(),
                execution.getAmount(), transactionExists ? execution.getTransactionId() : null, execution.getFailureReason(),
                execution.getExpiresOn(), AppClock.toLocal(execution.getProcessedAt()));
    }
}
