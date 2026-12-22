package vn.finora.category.repository;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import vn.finora.category.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findByIdAndUserId(Long id, Long userId);

    List<Category> findByUserIdAndIdIn(Long userId, Collection<Long> ids);

    /** Theo loại, rồi theo tên, danh mục "Khác" cuối cùng. */
    @Query("""
            SELECT c FROM Category c WHERE c.userId = :userId
            ORDER BY c.type, CASE WHEN c.systemKey IS NULL THEN 0 ELSE 1 END, c.name, c.id""")
    List<Category> findAllSorted(Long userId);

    @Lock(LockModeType.PESSIMISTIC_READ)
    Optional<Category> findWithLockByIdAndUserId(Long id, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Category c WHERE c.id = :id AND c.userId = :userId")
    Optional<Category> lockForChange(Long id, Long userId);
}
