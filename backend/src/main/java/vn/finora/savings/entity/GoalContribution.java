package vn.finora.savings.entity;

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

/**
 * Lần góp hoặc rút, luôn đi theo một giao dịch TRANSFER và chỉ được ghi bởi {@code GoalContributionHook}.
 * Không dùng {@code @SQLRestriction}: hook cần thấy cả bản ghi đã xoá mềm để khôi phục.
 */
@Entity
@Table(name = "goal_contributions")
public class GoalContribution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long userId;

    @Column(nullable = false, updatable = false)
    private Long goalId;

    @Column(nullable = false, updatable = false)
    private Long transactionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ContributionDirection direction;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate contributionDate;

    private Instant deletedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected GoalContribution() {
    }

    public GoalContribution(Long userId, Long goalId, Long transactionId) {
        this.userId = userId;
        this.goalId = goalId;
        this.transactionId = transactionId;
    }

    /** Cho khớp giao dịch đang có hiệu lực, kể cả giao dịch vừa được khôi phục. */
    public void follow(ContributionDirection direction, BigDecimal amount, LocalDate date) {
        this.direction = direction;
        this.amount = amount;
        this.contributionDate = date;
        this.deletedAt = null;
    }

    public void delete(Instant at) {
        deletedAt = at;
    }

    public Long getId() {
        return id;
    }

    public Long getGoalId() {
        return goalId;
    }

    public Long getTransactionId() {
        return transactionId;
    }

    public ContributionDirection getDirection() {
        return direction;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getContributionDate() {
        return contributionDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
