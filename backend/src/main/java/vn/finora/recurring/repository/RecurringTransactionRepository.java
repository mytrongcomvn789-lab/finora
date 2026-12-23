package vn.finora.recurring.repository;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import vn.finora.recurring.entity.RecurringTransaction;

public interface RecurringTransactionRepository extends JpaRepository<RecurringTransaction, Long> {

    Optional<RecurringTransaction> findByIdAndUserId(Long id, Long userId);

    /** Kỳ kế tiếp gần nhất trước, quy tắc đã kết thúc ở cuối. */
    @Query("SELECT r FROM RecurringTransaction r WHERE r.userId = :userId ORDER BY r.nextRunDate NULLS LAST, r.id")
    List<RecurringTransaction> findAllSorted(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RecurringTransaction r WHERE r.id = :id AND r.userId = :userId")
    Optional<RecurringTransaction> lockForChange(Long id, Long userId);

    /**
     * Khoá một quy tắc đến hạn của bất kỳ người dùng nào; chỉ dùng cho bộ lập lịch, không dùng cho request.
     * Bỏ qua quy tắc đang bị khoá: nơi khác đang xử lý hoặc người dùng đang sửa, lượt sau sẽ lấy lại.
     */
    @Query(nativeQuery = true, value = """
            SELECT * FROM recurring_transactions
            WHERE status = 'ACTIVE' AND next_run_date <= :today AND NOT (id = ANY(:excludedIds))
            ORDER BY next_run_date, id LIMIT 1 FOR UPDATE SKIP LOCKED""")
    Optional<RecurringTransaction> lockNextDue(LocalDate today, Long[] excludedIds);

    /** Quy tắc đang chạy của mọi người dùng có kỳ kế tiếp vào ngày này; chỉ dùng cho bộ lập lịch. */
    @Query("SELECT r FROM RecurringTransaction r WHERE r.status = ACTIVE AND r.nextRunDate = :date ORDER BY r.id")
    List<RecurringTransaction> findActiveDueOn(LocalDate date);

    @Query("SELECT COUNT(r) > 0 FROM RecurringTransaction r WHERE r.userId = :userId AND (r.walletId = :walletId OR r.toWalletId = :walletId)")
    boolean existsOnWallet(Long userId, Long walletId);

    boolean existsByUserIdAndCategoryId(Long userId, Long categoryId);
}
