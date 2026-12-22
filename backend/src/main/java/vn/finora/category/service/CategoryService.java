package vn.finora.category.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.category.dto.CategoryResponse;
import vn.finora.category.dto.SaveCategoryRequest;
import vn.finora.category.entity.Category;
import vn.finora.category.entity.CategoryStatus;
import vn.finora.category.entity.CategoryType;
import vn.finora.category.repository.CategoryRepository;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.web.StatusFilter;

@Service
public class CategoryService {

    private final CategoryRepository categories;

    private final List<CategoryUsage> usages;

    CategoryService(CategoryRepository categories, List<CategoryUsage> usages) {
        this.categories = categories;
        this.usages = usages;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list(Long userId, CategoryType type, StatusFilter status) {
        return categories.findAllSorted(userId).stream()
                .filter(category -> (type == null || category.getType() == type) && status.accepts(category.getStatus()))
                .map(CategoryResponse::of)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse get(Long userId, Long id) {
        return CategoryResponse.of(categories.findByIdAndUserId(id, userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND)));
    }

    @Transactional
    public CategoryResponse create(Long userId, SaveCategoryRequest request) {
        return save(new Category(userId), request);
    }

    @Transactional
    public CategoryResponse update(Long userId, Long id, SaveCategoryRequest request) {
        Category category = lock(userId, id);
        if (category.getType() != request.type() && (category.isSystem() || findUsage(userId, id).isPresent())) {
            throw new ApiException(ErrorCode.CATEGORY_TYPE_CHANGE_NOT_ALLOWED);
        }
        return save(category, request);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Category category = lock(userId, id);
        requireNotSystem(category);
        findUsage(userId, id).ifPresent(code -> {
            throw new ApiException(code);
        });
        categories.delete(category);
    }

    @Transactional
    public CategoryResponse archive(Long userId, Long id) {
        Category category = lock(userId, id);
        requireNotSystem(category);
        return changeStatus(category, CategoryStatus.ARCHIVED);
    }

    @Transactional
    public CategoryResponse unarchive(Long userId, Long id) {
        return changeStatus(lock(userId, id), CategoryStatus.ACTIVE);
    }

    private CategoryResponse changeStatus(Category category, CategoryStatus status) {
        category.setStatus(status);
        return CategoryResponse.of(categories.saveAndFlush(category));
    }

    private CategoryResponse save(Category category, SaveCategoryRequest request) {
        if (!CategoryIcons.ALLOWED.contains(request.icon())) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "icon", "Biểu tượng không có trong danh sách");
        }
        category.setDetails(request.type(), request.name(), request.icon(), request.color(), request.description());
        return CategoryResponse.of(categories.saveAndFlush(category));
    }

    private Category lock(Long userId, Long id) {
        return categories.lockForChange(id, userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    private Optional<ErrorCode> findUsage(Long userId, Long id) {
        return usages.stream().flatMap(usage -> usage.find(userId, id).stream()).findFirst();
    }

    private static void requireNotSystem(Category category) {
        if (category.isSystem()) {
            throw new ApiException(ErrorCode.CATEGORY_SYSTEM_LOCKED);
        }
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
