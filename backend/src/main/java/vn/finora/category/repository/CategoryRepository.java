package vn.finora.category.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.finora.category.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {
}
