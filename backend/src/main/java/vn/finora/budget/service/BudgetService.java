package vn.finora.budget.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.budget.dto.BudgetDetails;
import vn.finora.budget.dto.BudgetResponse;
import vn.finora.budget.dto.CreateBudgetRequest;
import vn.finora.budget.dto.UpdateBudgetRequest;
import vn.finora.budget.entity.Budget;
import vn.finora.budget.entity.BudgetPeriod;
import vn.finora.budget.repository.BudgetRepository;
import vn.finora.category.entity.Category;
import vn.finora.category.entity.CategoryStatus;
import vn.finora.category.entity.CategoryType;
import vn.finora.category.service.CategoryService;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.validation.Dates;

@Service
public class BudgetService {

    private final BudgetRepository budgets;
    private final BudgetViews views;
    private final CategoryService categories;
    private final Clock clock;

    BudgetService(BudgetRepository budgets, BudgetViews views, CategoryService categories, Clock clock) {
        this.budgets = budgets;
        this.views = views;
        this.categories = categories;
        this.clock = clock;
    }

    /** @param date xem mức dùng của kỳ chứa ngày này; null là hôm nay */
    @Transactional(readOnly = true)
    public List<BudgetResponse> list(Long userId, LocalDate date) {
        if (date != null) {
            Dates.requireUsable("date", date);
        }
        return views.all(userId, budgets.findAllSorted(userId), date == null ? today() : date);
    }

    @Transactional(readOnly = true)
    public BudgetResponse get(Long userId, Long id, int periods) {
        return views.withHistory(userId, find(userId, id), today(), periods);
    }

    @Transactional
    public BudgetResponse create(Long userId, CreateBudgetRequest request) {
        return save(userId, new Budget(userId), request);
    }

    @Transactional
    public BudgetResponse update(Long userId, Long id, UpdateBudgetRequest request) {
        Budget budget = find(userId, id);
        if (budget.getVersion() != request.version()) {
            throw ApiException.changedElsewhere();
        }
        return save(userId, budget, request);
    }

    /** Xoá hẳn; các khoản chi không bị ảnh hưởng. */
    @Transactional
    public void delete(Long userId, Long id) {
        budgets.delete(find(userId, id));
    }

    private BudgetResponse save(Long userId, Budget budget, BudgetDetails details) {
        requireUsableDates(details);
        requireUsableCategory(userId, details.categoryId(), budget.getCategoryId());
        budget.setDetails(details.name(), details.categoryId(), details.amount(), details.period(), details.startDate(), details.endDate());
        return views.one(userId, budgets.saveAndFlush(budget), today());
    }

    private static void requireUsableDates(BudgetDetails details) {
        Dates.requireUsable("startDate", details.startDate());
        if (details.endDate() == null) {
            if (details.period() == BudgetPeriod.CUSTOM) {
                throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "endDate", "Chọn ngày kết thúc");
            }
            return;
        }
        Dates.requireUsable("endDate", details.endDate());
        if (details.endDate().isBefore(details.startDate())) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "endDate", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        }
    }

    /** Danh mục đã lưu trữ chỉ giữ lại được nếu ngân sách vốn đã dùng nó. */
    private void requireUsableCategory(Long userId, Long categoryId, Long alreadyUsed) {
        if (categoryId == null) {
            return;
        }
        Category category = categories.findForUse(userId, categoryId)
                .orElseThrow(() -> ApiException.onField(ErrorCode.NOT_FOUND, "categoryId", "Không tìm thấy danh mục"));
        if (category.getType() != CategoryType.EXPENSE) {
            throw ApiException.onField(ErrorCode.CATEGORY_TYPE_MISMATCH, "categoryId", "Ngân sách chỉ dùng danh mục chi tiêu");
        }
        if (category.getStatus() == CategoryStatus.ARCHIVED && !categoryId.equals(alreadyUsed)) {
            throw ApiException.onField(ErrorCode.CATEGORY_ARCHIVED, "categoryId", "Danh mục đã lưu trữ, không dùng cho ngân sách mới");
        }
    }

    private Budget find(Long userId, Long id) {
        return budgets.findByIdAndUserId(id, userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
