package vn.finora.recurring.repository;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import vn.finora.recurring.entity.RecurringExecution;

public interface RecurringExecutionRepository extends JpaRepository<RecurringExecution, Long> {

    Page<RecurringExecution> findByUserIdAndRecurringTransactionIdOrderByScheduledDateDesc(Long userId, Long ruleId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM RecurringExecution e WHERE e.id = :id AND e.recurringTransactionId = :ruleId AND e.userId = :userId")
    Optional<RecurringExecution> lockForChange(Long id, Long ruleId, Long userId);

    @Query("SELECT MAX(e.scheduledDate) FROM RecurringExecution e WHERE e.userId = :userId AND e.recurringTransactionId = :ruleId")
    Optional<LocalDate> findLastScheduledDate(Long userId, Long ruleId);

    boolean existsByUserIdAndRecurringTransactionIdAndScheduledDate(Long userId, Long ruleId, LocalDate scheduledDate);

    /** Số kỳ còn xác nhận được theo quy tắc; quy tắc không có kỳ nào thì không có trong kết quả. */
    @Query("""
            SELECT e.recurringTransactionId AS ruleId, COUNT(e) AS total FROM RecurringExecution e
            WHERE e.userId = :userId AND e.recurringTransactionId IN :ruleIds
              AND e.status = PENDING_CONFIRMATION AND e.expiresOn > :today
            GROUP BY e.recurringTransactionId""")
    List<PendingCount> countPending(Long userId, Collection<Long> ruleIds, LocalDate today);

    interface PendingCount {

        Long getRuleId();

        int getTotal();
    }

    /** Hết hạn các kỳ chờ của mọi người dùng và trả về các kỳ đó; chỉ dùng cho bộ lập lịch, phải gọi trong transaction. */
    @Query(nativeQuery = true, value = """
            UPDATE recurring_execution_logs e SET status = 'EXPIRED', processed_at = :now, updated_at = :now
            FROM recurring_transactions r
            WHERE r.id = e.recurring_transaction_id AND e.status = 'PENDING_CONFIRMATION' AND e.expires_on <= :today
            RETURNING e.user_id AS "userId", r.id AS "ruleId", e.scheduled_date AS "scheduledDate", e.id, r.name, e.amount""")
    List<ExpiredExecution> expirePending(LocalDate today, Instant now);

    interface ExpiredExecution {

        Long getId();

        Long getUserId();

        Long getRuleId();

        String getName();

        BigDecimal getAmount();

        LocalDate getScheduledDate();
    }
}
