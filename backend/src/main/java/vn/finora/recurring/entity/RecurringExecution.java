package vn.finora.recurring.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/** Kết quả của một kỳ. Mỗi kỳ của một quy tắc chỉ có một bản ghi; phải khoá quy tắc trước khi ghi. */
@Entity
@Table(name = "recurring_execution_logs")
public class RecurringExecution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long userId;

    @Column(nullable = false, updatable = false)
    private Long recurringTransactionId;

    @Column(nullable = false, updatable = false)
    private LocalDate scheduledDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ExecutionStatus status;

    private Long transactionId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    private LocalDate expiresOn;

    @Column(length = 500)
    private String failureReason;

    private Instant processedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected RecurringExecution() {
    }

    /** Kỳ kế tiếp của quy tắc; phải gọi một trong các hàm đổi trạng thái trước khi lưu. */
    public RecurringExecution(RecurringTransaction rule) {
        this.userId = rule.getUserId();
        this.recurringTransactionId = rule.getId();
        this.scheduledDate = rule.getNextRunDate();
        this.amount = rule.getAmount();
    }

    public void awaitConfirmation(LocalDate expiresOn) {
        status = ExecutionStatus.PENDING_CONFIRMATION;
        this.expiresOn = expiresOn;
    }

    public void complete(Long transactionId, BigDecimal amount, Instant at) {
        this.transactionId = transactionId;
        this.amount = amount;
        finish(ExecutionStatus.COMPLETED, at);
    }

    public void skip(Instant at) {
        finish(ExecutionStatus.SKIPPED, at);
    }

    public void expire(LocalDate expiresOn, Instant at) {
        this.expiresOn = expiresOn;
        finish(ExecutionStatus.EXPIRED, at);
    }

    public void fail(String reason, Instant at) {
        failureReason = reason;
        finish(ExecutionStatus.FAILED, at);
    }

    private void finish(ExecutionStatus result, Instant at) {
        status = result;
        processedAt = at;
    }

    /** Hết hạn tính theo ngày, không đợi bộ lập lịch đổi trạng thái. */
    public boolean canBeConfirmed(LocalDate today) {
        return status == ExecutionStatus.PENDING_CONFIRMATION && expiresOn.isAfter(today);
    }

    public Long getId() {
        return id;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public ExecutionStatus getStatus() {
        return status;
    }

    public Long getTransactionId() {
        return transactionId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }
}
