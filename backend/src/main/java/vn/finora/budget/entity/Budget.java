package vn.finora.budget.entity;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import vn.finora.common.time.DateRange;

/** Quy tắc ngân sách, tự lặp theo kỳ (PRD A12). */
@Entity
@Table(name = "budgets")
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long userId;

    @Column(nullable = false, length = 100)
    private String name;

    /** Null là ngân sách tổng, tính mọi khoản chi. */
    private Long categoryId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private BudgetPeriod period;

    @Column(nullable = false)
    private LocalDate startDate;

    private LocalDate endDate;

    @Version
    @Column(nullable = false)
    private long version;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected Budget() {
    }

    public Budget(Long userId) {
        this.userId = userId;
    }

    public void setDetails(String name, Long categoryId, BigDecimal amount, BudgetPeriod period, LocalDate startDate, LocalDate endDate) {
        this.name = name;
        this.categoryId = categoryId;
        this.amount = amount;
        this.period = period;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    /** Kỳ chứa ngày này, đã cắt theo ngày bắt đầu và kết thúc của ngân sách; rỗng nếu ngân sách không có hiệu lực vào ngày đó. */
    public Optional<DateRange> periodAt(LocalDate date) {
        if (date.isBefore(startDate) || endDate != null && date.isAfter(endDate)) {
            return Optional.empty();
        }
        if (period == BudgetPeriod.CUSTOM) {
            return Optional.of(new DateRange(startDate, endDate));
        }
        DateRange calendar = period.containing(date);
        return Optional.of(new DateRange(
                calendar.from().isBefore(startDate) ? startDate : calendar.from(),
                endDate != null && calendar.to().isAfter(endDate) ? endDate : calendar.to()));
    }

    /** Các kỳ đã kết thúc trước ngày này, mới nhất trước. */
    public List<DateRange> periodsEndedBefore(LocalDate date, int limit) {
        List<DateRange> ended = new ArrayList<>();
        LocalDate last = periodAt(date).map(current -> current.from().minusDays(1))
                .orElse(endDate != null && date.isAfter(endDate) ? endDate : date);
        Optional<DateRange> period = periodAt(last);
        while (period.isPresent() && ended.size() < limit) {
            ended.add(period.get());
            period = periodAt(period.get().from().minusDays(1));
        }
        return ended;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BudgetPeriod getPeriod() {
        return period;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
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
