package vn.finora.category.service;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.category.entity.Category;
import vn.finora.category.repository.CategoryRepository;

@Service
public class CategoryService {

    private final CategoryRepository categories;

    CategoryService(CategoryRepository categories) {
        this.categories = categories;
    }

    /** Danh mục theo id; danh mục của người khác không có trong kết quả. */
    @Transactional(readOnly = true)
    public Map<Long, Category> findAll(Long userId, Collection<Long> ids) {
        return ids.isEmpty() ? Map.of()
                : categories.findByUserIdAndIdIn(userId, ids).stream().collect(Collectors.toMap(Category::getId, Function.identity()));
    }

    /** Lấy danh mục để gắn vào bản ghi mới; danh mục không bị sửa hay xoá cho tới hết transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Category> findForUse(Long userId, Long id) {
        return categories.findWithLockByIdAndUserId(id, userId);
    }
}
