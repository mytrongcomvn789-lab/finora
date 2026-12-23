package vn.finora.wallet.repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.finora.wallet.entity.Wallet;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

    Optional<Wallet> findByIdAndUserId(Long id, Long userId);

    List<Wallet> findByUserIdAndIdIn(Long userId, Collection<Long> ids);

    /** Ví đang hoạt động đứng trước, rồi theo thứ tự tạo. */
    List<Wallet> findByUserIdOrderByStatusAscCreatedAtAscIdAsc(Long userId);

    @Query("SELECT COALESCE(SUM(w.currentBalance), 0) FROM Wallet w WHERE w.userId = :userId AND w.status = ACTIVE")
    BigDecimal totalActiveBalance(Long userId);

    @Query("SELECT w FROM Wallet w WHERE w.userId = :userId AND w.status = ACTIVE AND w.currentBalance < 0 ORDER BY w.createdAt, w.id")
    List<Wallet> findActiveNegative(Long userId);
}
