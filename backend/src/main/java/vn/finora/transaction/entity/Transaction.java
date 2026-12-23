package vn.finora.transaction.entity;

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
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.UpdateTimestamp;

/** Giao dịch. Truy vấn thường không thấy bản ghi đã xoá mềm; muốn thấy phải dùng truy vấn native. */
@Entity
@Table(name = "transactions")
@SQLRestriction("deleted_at IS NULL")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TransactionType type;

    @Column(nullable = false)
    private Long walletId;

    private Long toWalletId;

    private Long categoryId;

    /** Dương; riêng {@code ADJUSTMENT} có dấu. */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(length = 100)
    private String title;

    @Column(length = 1000)
    private String note;

    @Column(nullable = false)
    private LocalDate transactionDate;

    @Column(updatable = false)
    private UUID clientRequestId;

    @Column(name = "is_opening_balance", nullable = false, updatable = false)
    private boolean openingBalance;

    @Column(updatable = false)
    private Long recurringTransactionId;

    private Instant deletedAt;

    @Version
    @Column(nullable = false)
    private long version;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected Transaction() {
    }

    public Transaction(Long userId, UUID clientRequestId) {
        this.userId = userId;
        this.clientRequestId = clientRequestId;
    }

    /** Giao dịch sinh ra từ một kỳ của quy tắc định kỳ. */
    public static Transaction fromRecurring(Long userId, Long recurringTransactionId) {
        Transaction transaction = new Transaction(userId, null);
        transaction.recurringTransactionId = recurringTransactionId;
        return transaction;
    }

    /** Số dư đầu kỳ của ví, chỉ sửa được qua ví. */
    public static Transaction openingBalance(Long userId, Long walletId, BigDecimal amount, LocalDate date) {
        Transaction transaction = new Transaction(userId, null);
        transaction.setDetails(TransactionType.ADJUSTMENT, walletId, null, null, amount, "Số dư đầu kỳ", null, date);
        transaction.openingBalance = true;
        return transaction;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public void setDetails(TransactionType type, Long walletId, Long toWalletId, Long categoryId, BigDecimal amount,
            String title, String note, LocalDate transactionDate) {
        this.type = type;
        this.walletId = walletId;
        this.toWalletId = toWalletId;
        this.categoryId = categoryId;
        this.amount = amount;
        this.title = title;
        this.note = note;
        this.transactionDate = transactionDate;
    }

    public void delete(Instant at) {
        deletedAt = at;
    }

    public void restore() {
        deletedAt = null;
    }

    public Long getId() {
        return id;
    }

    public TransactionType getType() {
        return type;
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

    public BigDecimal getAmount() {
        return amount;
    }

    public String getTitle() {
        return title;
    }

    public String getNote() {
        return note;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public boolean isOpeningBalance() {
        return openingBalance;
    }

    public Long getRecurringTransactionId() {
        return recurringTransactionId;
    }

    public Instant getDeletedAt() {
        return deletedAt;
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
