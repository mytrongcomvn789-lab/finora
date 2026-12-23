package vn.finora.savings.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.finora.savings.entity.ContributionDirection;
import vn.finora.savings.entity.GoalContribution;

public interface GoalContributionRepository extends JpaRepository<GoalContribution, Long> {

    /** Gồm cả bản ghi đã xoá mềm. */
    List<GoalContribution> findByUserIdAndTransactionId(Long userId, Long transactionId);

    /** Gồm cả bản ghi đã xoá mềm: gửi lặp vẫn trả lại đúng lần góp cũ. */
    Optional<GoalContribution> findByUserIdAndGoalIdAndTransactionId(Long userId, Long goalId, Long transactionId);

    Page<GoalContribution> findByUserIdAndGoalIdAndDeletedAtIsNull(Long userId, Long goalId, Pageable pageable);

    @Query("""
            SELECT c.transactionId AS transactionId, g.id AS goalId, g.name AS goalName, c.direction AS direction
            FROM GoalContribution c JOIN SavingsGoal g ON g.id = c.goalId
            WHERE c.userId = :userId AND g.userId = :userId AND c.transactionId IN :transactionIds AND c.deletedAt IS NULL
            ORDER BY c.id""")
    List<Link> findLinks(Long userId, Collection<Long> transactionIds);

    interface Link {

        Long getTransactionId();

        Long getGoalId();

        String getGoalName();

        ContributionDirection getDirection();
    }
}
