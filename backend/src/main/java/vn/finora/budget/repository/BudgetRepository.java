package vn.finora.budget.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.finora.budget.entity.Budget;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    Optional<Budget> findByIdAndUserId(Long id, Long userId);

    /** Ngân sách tổng trước, rồi theo tên. */
    @Query("""
            SELECT b FROM Budget b WHERE b.userId = :userId
            ORDER BY CASE WHEN b.categoryId IS NULL THEN 0 ELSE 1 END, b.name, b.id""")
    List<Budget> findAllSorted(Long userId);

    boolean existsByUserIdAndCategoryId(Long userId, Long categoryId);
}
