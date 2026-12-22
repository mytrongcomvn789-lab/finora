package vn.finora.category.repository;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import vn.finora.category.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByUserIdAndIdIn(Long userId, Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_READ)
    Optional<Category> findWithLockByIdAndUserId(Long id, Long userId);
}
