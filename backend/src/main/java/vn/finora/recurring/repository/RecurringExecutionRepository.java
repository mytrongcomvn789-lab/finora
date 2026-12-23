package vn.finora.recurring.repository;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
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

    /** Hết hạn các kỳ chờ của mọi người dùng; chỉ dùng cho bộ lập lịch. */
    @Transactional
    @Modifying
    @Query("""
            UPDATE RecurringExecution e SET e.status = EXPIRED, e.processedAt = :now, e.updatedAt = :now
            WHERE e.status = PENDING_CONFIRMATION AND e.expiresOn <= :today""")
    int expirePending(LocalDate today, Instant now);
}
