package vn.finora.savings.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.finora.savings.entity.SavingsGoal;

public interface SavingsGoalRepository extends JpaRepository<SavingsGoal, Long> {

    Optional<SavingsGoal> findByIdAndUserId(Long id, Long userId);

    /** Chỉ lấy id ví, không nạp mục tiêu vào bộ nhớ trước khi khoá ví. */
    @Query("SELECT g.walletId FROM SavingsGoal g WHERE g.id = :id AND g.userId = :userId")
    Optional<Long> findWalletId(Long id, Long userId);

    List<SavingsGoal> findByUserIdOrderByCreatedAtAscIdAsc(Long userId);

    List<SavingsGoal> findByUserIdAndWalletIdIn(Long userId, Collection<Long> walletIds);
}
