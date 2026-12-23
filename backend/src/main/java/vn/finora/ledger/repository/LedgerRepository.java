package vn.finora.ledger.repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vn.finora.ledger.entity.LedgerEntry;

public interface LedgerRepository extends JpaRepository<LedgerEntry, Long> {

    List<LedgerEntry> findByUserIdAndTransactionId(Long userId, Long transactionId);

    /** Khoá theo id tăng dần trong một câu lệnh, để hai giao dịch chạm cùng tập ví không deadlock. */
    @Query(nativeQuery = true, value = """
            SELECT id, type = 'SAVINGS' AS savings, status = 'ARCHIVED' AS archived, current_balance AS "currentBalance"
            FROM wallets
            WHERE user_id = :userId AND id IN (:walletIds)
            ORDER BY id
            FOR UPDATE""")
    List<LockedWallet> lockWallets(Long userId, Collection<Long> walletIds);

    @Modifying
    @Query(nativeQuery = true, value = """
            UPDATE wallets SET current_balance = current_balance + :delta, updated_at = now()
            WHERE id = :walletId AND user_id = :userId""")
    int addToBalance(Long userId, Long walletId, BigDecimal delta);

    /** Ví của mọi người dùng có số dư khác tổng bút toán. Chỉ dùng cho job đối soát, không dùng cho request. */
    @Query(nativeQuery = true, value = """
            SELECT w.id
            FROM wallets w
            LEFT JOIN ledger_entries l ON l.wallet_id = w.id
            GROUP BY w.id, w.current_balance
            HAVING w.current_balance <> COALESCE(SUM(l.amount), 0)
            ORDER BY w.id""")
    List<Long> findMismatchedWalletIds();
}
