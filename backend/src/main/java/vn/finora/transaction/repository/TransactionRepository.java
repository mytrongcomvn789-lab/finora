package vn.finora.transaction.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.transaction.entity.Transaction;

public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    List<Transaction> findByUserIdAndIdIn(Long userId, Collection<Long> ids);

    @Query(nativeQuery = true, value = "SELECT * FROM transactions WHERE id = :id AND user_id = :userId")
    Optional<Transaction> findIncludingDeleted(Long id, Long userId);

    /** Gồm cả bản ghi đã xoá mềm: gửi lặp không được tạo lại giao dịch người dùng đã xoá. */
    @Query(nativeQuery = true, value = "SELECT * FROM transactions WHERE user_id = :userId AND client_request_id = :clientRequestId")
    Optional<Transaction> findByClientRequest(Long userId, UUID clientRequestId);

    /** Đọc thẳng từ database, không qua bản đã nạp trong bộ nhớ. */
    @Query(nativeQuery = true, value = "SELECT version FROM transactions WHERE id = :id AND user_id = :userId")
    Optional<Long> findCurrentVersion(Long id, Long userId);

    List<Transaction> findByUserIdAndOpeningBalanceTrueAndWalletIdIn(Long userId, Collection<Long> walletIds);

    @Query("""
            SELECT COUNT(t) > 0 FROM Transaction t
            WHERE t.userId = :userId AND (t.walletId = :walletId OR t.toWalletId = :walletId) AND t.openingBalance = FALSE""")
    boolean existsOnWallet(Long userId, Long walletId);

    /** Xoá cứng, gồm cả bản ghi đã xoá mềm; bút toán xoá theo. */
    @Modifying
    @Query(nativeQuery = true, value = "DELETE FROM transactions WHERE user_id = :userId AND :walletId IN (wallet_id, to_wallet_id)")
    void purgeWallet(Long userId, Long walletId);

    /** Gồm cả bản ghi đã xoá mềm, vì hoàn tác vẫn cần danh mục. */
    @Query(nativeQuery = true, value = "SELECT EXISTS (SELECT 1 FROM transactions WHERE user_id = :userId AND category_id = :categoryId)")
    boolean existsInCategory(Long userId, Long categoryId);

    /**
     * Xoá cứng một lô giao dịch của mọi người dùng; chỉ dùng cho job dọn dẹp, không dùng cho request.
     * Bỏ qua dòng đang bị khoá, vì có thể người dùng đang hoàn tác.
     */
    @Transactional
    @Modifying
    @Query(nativeQuery = true, value = """
            DELETE FROM transactions WHERE id IN (
                SELECT id FROM transactions WHERE deleted_at < :cutoff
                ORDER BY deleted_at LIMIT :limit FOR UPDATE SKIP LOCKED)""")
    int purgeDeletedBefore(Instant cutoff, int limit);
}
