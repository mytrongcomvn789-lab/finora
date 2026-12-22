package vn.finora.category.service;

import static vn.finora.category.entity.CategoryType.EXPENSE;
import static vn.finora.category.entity.CategoryType.INCOME;

import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.category.entity.Category;
import vn.finora.category.entity.CategorySystemKey;
import vn.finora.category.entity.CategoryType;
import vn.finora.category.repository.CategoryRepository;

/** Bộ danh mục mặc định, mỗi người dùng nhận một bản riêng khi đăng ký (docs/DATABASE.md §8, PRD A11). */
@Component
public class DefaultCategories {

    private record Template(CategoryType type, String name, String icon, String color, CategorySystemKey systemKey) {

        Template(CategoryType type, String name, String icon, String color) {
            this(type, name, icon, color, null);
        }
    }

    private static final List<Template> TEMPLATES = List.of(
            new Template(EXPENSE, "Ăn uống", "utensils", "#F97316"),
            new Template(EXPENSE, "Di chuyển", "car", "#0EA5E9"),
            new Template(EXPENSE, "Mua sắm", "shopping-bag", "#EC4899"),
            new Template(EXPENSE, "Giải trí", "clapperboard", "#8B5CF6"),
            new Template(EXPENSE, "Nhà ở", "house", "#14B8A6"),
            new Template(EXPENSE, "Hoá đơn và tiện ích", "receipt", "#EAB308"),
            new Template(EXPENSE, "Sức khoẻ", "heart-pulse", "#EF4444"),
            new Template(EXPENSE, "Giáo dục", "graduation-cap", "#6366F1"),
            new Template(EXPENSE, "Chăm sóc cá nhân", "sparkles", "#D946EF"),
            new Template(EXPENSE, "Khác", "circle-ellipsis", "#71717A", CategorySystemKey.OTHER_EXPENSE),
            new Template(INCOME, "Lương", "wallet", "#16A34A"),
            new Template(INCOME, "Thưởng", "gift", "#F59E0B"),
            new Template(INCOME, "Làm tự do", "laptop", "#0EA5E9"),
            new Template(INCOME, "Kinh doanh", "store", "#8B5CF6"),
            new Template(INCOME, "Thu nhập đầu tư", "trending-up", "#14B8A6"),
            new Template(INCOME, "Quà tặng", "heart-handshake", "#EC4899"),
            new Template(INCOME, "Khác", "circle-ellipsis", "#71717A", CategorySystemKey.OTHER_INCOME));

    private final CategoryRepository categories;

    DefaultCategories(CategoryRepository categories) {
        this.categories = categories;
    }

    /** Phải chạy trong transaction tạo người dùng, để không có người dùng nào thiếu danh mục. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void createFor(Long userId) {
        categories.saveAll(TEMPLATES.stream()
                .map(t -> Category.ofDefault(userId, t.type(), t.name(), t.icon(), t.color(), t.systemKey()))
                .toList());
    }
}
