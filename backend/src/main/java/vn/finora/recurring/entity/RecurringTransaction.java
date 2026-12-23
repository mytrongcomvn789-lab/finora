package vn.finora.recurring.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/** Quy tắc định kỳ. {@code nextRunDate} chỉ trống khi quy tắc đã kết thúc. */
@Entity
@Table(name = "recurring_transactions")
public class RecurringTransaction {

    private static final int MAX_DAYS_TO_CONFIRM = 7;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long userId;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RecurringTransactionType type;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private Long walletId;

    private Long toWalletId;

    private Long categoryId;

    @Column(length = 1000)
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RecurringFrequency frequency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RecurringMode mode;

    @Column(nullable = false)
    private LocalDate startDate;

    private LocalDate endDate;

    private LocalDate nextRunDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RecurringStatus status = RecurringStatus.ACTIVE;

    @Version
    @Column(nullable = false)
    private long version;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected RecurringTransaction() {
    }

    public RecurringTransaction(Long userId) {
        this.userId = userId;
    }

    /** Nội dung của giao dịch sinh ra ở mỗi kỳ. */
    public void setDetails(String name, RecurringTransactionType type, BigDecimal amount, Long walletId, Long toWalletId,
            Long categoryId, String note, RecurringMode mode) {
        this.name = name;
        this.type = type;
        this.amount = amount;
        this.walletId = walletId;
        this.toWalletId = toWalletId;
        this.categoryId = categoryId;
        this.note = note;
        this.mode = mode;
    }

    /**
     * Đổi lịch rồi tính lại kỳ kế tiếp. Quy tắc đang chạy mà không đổi ngày bắt đầu hay tần suất thì giữ nguyên kỳ kế tiếp:
     * kỳ đã đến hạn nhưng bộ lập lịch chưa kịp xử lý không được mất chỉ vì người dùng sửa tên.
     *
     * @param earliest kỳ kế tiếp không được trước ngày này
     */
    public void setSchedule(RecurringFrequency frequency, LocalDate startDate, LocalDate endDate, LocalDate earliest) {
        boolean keepNext = status == RecurringStatus.ACTIVE && nextRunDate != null
                && frequency == this.frequency && startDate.equals(this.startDate);
        this.frequency = frequency;
        this.startDate = startDate;
        this.endDate = endDate;
        moveTo(keepNext ? nextRunDate : earliest);
    }

    /** Chuyển sang kỳ đầu tiên không trước {@code date}; hết kỳ thì kết thúc, còn kỳ thì quy tắc đã kết thúc chạy lại. */
    private void moveTo(LocalDate date) {
        nextRunDate = occurrenceFrom(date);
        if (nextRunDate == null) {
            status = RecurringStatus.ENDED;
        } else if (status == RecurringStatus.ENDED) {
            status = RecurringStatus.ACTIVE;
        }
    }

    /** Kỳ đầu tiên không trước {@code date}, hoặc null nếu đã qua ngày kết thúc. */
    private LocalDate occurrenceFrom(LocalDate date) {
        LocalDate next = RecurrenceCalculator.nextOnOrAfter(startDate, frequency, date);
        return endDate != null && next.isAfter(endDate) ? null : next;
    }

    /** Kỳ {@code nextRunDate} đã xử lý xong. */
    public void advance() {
        moveTo(nextRunDate.plusDays(1));
    }

    public void pause() {
        status = RecurringStatus.PAUSED;
    }

    /** Chạy tiếp, không bù các kỳ trong lúc tạm dừng. */
    public void resume(LocalDate earliest) {
        status = RecurringStatus.ACTIVE;
        moveTo(earliest);
    }

    /** Ngày mà kỳ chờ xác nhận hết hạn: khi kỳ kế tiếp đến hạn, nhưng không quá 7 ngày (PRD A25). */
    public LocalDate expiryOf(LocalDate scheduledDate) {
        LocalDate latest = scheduledDate.plusDays(MAX_DAYS_TO_CONFIRM);
        LocalDate next = occurrenceFrom(scheduledDate.plusDays(1));
        return next != null && next.isBefore(latest) ? next : latest;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public RecurringTransactionType getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Long getWalletId() {
        return walletId;
    }

    public Long getToWalletId() {
        return toWalletId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public String getNote() {
        return note;
    }

    public RecurringFrequency getFrequency() {
        return frequency;
    }

    public RecurringMode getMode() {
        return mode;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public LocalDate getNextRunDate() {
        return nextRunDate;
    }

    public RecurringStatus getStatus() {
        return status;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
