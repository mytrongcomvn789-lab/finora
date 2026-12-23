package vn.finora.budget.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import vn.finora.budget.dto.BudgetLevel;
import vn.finora.budget.dto.BudgetResponse;
import vn.finora.budget.dto.BudgetResponse.CategoryRef;
import vn.finora.budget.dto.BudgetResponse.PeriodUsage;
import vn.finora.budget.entity.Budget;
import vn.finora.category.entity.Category;
import vn.finora.category.service.CategoryService;
import vn.finora.common.time.AppClock;
import vn.finora.common.time.DateRange;
import vn.finora.report.service.ReportCalculationService;
import vn.finora.report.service.ReportCalculationService.ExpenseScope;
import vn.finora.settings.dto.SettingsResponse;
import vn.finora.settings.service.SettingsService;

/** Dựng response kèm mức đã chi. Số truy vấn không phụ thuộc số ngân sách hay số kỳ. */
@Component
class BudgetViews {

    private final ReportCalculationService calculations;
    private final CategoryService categories;
    private final SettingsService settings;

    BudgetViews(ReportCalculationService calculations, CategoryService categories, SettingsService settings) {
        this.calculations = calculations;
        this.categories = categories;
        this.settings = settings;
    }

    private record Slot(Budget budget, DateRange period) {
    }

    /** Mỗi ngân sách với kỳ chứa {@code date}. */
    List<BudgetResponse> all(Long userId, List<Budget> budgets, LocalDate date) {
        Map<Long, PeriodUsage> current = budgets.stream()
                .flatMap(budget -> budget.periodAt(date).map(period -> new Slot(budget, period)).stream())
                .collect(Collectors.collectingAndThen(Collectors.toList(), slots -> {
                    Iterator<PeriodUsage> usages = usages(userId, slots).iterator();
                    return slots.stream().collect(Collectors.toMap(slot -> slot.budget().getId(), slot -> usages.next()));
                }));
        Map<Long, Category> found = categoriesOf(userId, budgets);
        return budgets.stream().map(budget -> toResponse(budget, found, current.get(budget.getId()), null)).toList();
    }

    BudgetResponse one(Long userId, Budget budget, LocalDate date) {
        return all(userId, List.of(budget), date).getFirst();
    }

    /** Một ngân sách, kèm tối đa {@code periods} kỳ đã kết thúc. */
    BudgetResponse withHistory(Long userId, Budget budget, LocalDate date, int periods) {
        Optional<DateRange> current = budget.periodAt(date);
        List<Slot> slots = new ArrayList<>();
        current.ifPresent(period -> slots.add(new Slot(budget, period)));
        budget.periodsEndedBefore(date, periods).forEach(period -> slots.add(new Slot(budget, period)));
        List<PeriodUsage> usages = usages(userId, slots);
        int ended = current.isPresent() ? 1 : 0;
        return toResponse(budget, categoriesOf(userId, List.of(budget)), current.isPresent() ? usages.getFirst() : null,
                usages.subList(ended, usages.size()));
    }

    private List<PeriodUsage> usages(Long userId, List<Slot> slots) {
        if (slots.isEmpty()) {
            return List.of();
        }
        SettingsResponse thresholds = settings.get(userId);
        Iterator<BigDecimal> spent = calculations.expenses(userId,
                slots.stream().map(slot -> new ExpenseScope(slot.budget().getCategoryId(), slot.period())).toList()).iterator();
        return slots.stream().map(slot -> usage(slot, spent.next(), thresholds)).toList();
    }

    private static PeriodUsage usage(Slot slot, BigDecimal spent, SettingsResponse thresholds) {
        BigDecimal amount = slot.budget().getAmount();
        return new PeriodUsage(slot.period().from(), slot.period().to(), spent, amount.subtract(spent),
                spent.movePointRight(2).divide(amount, 2, RoundingMode.HALF_UP),
                BudgetLevel.of(spent, amount, thresholds.budgetWarningThreshold(), thresholds.budgetExceededThreshold()));
    }

    private Map<Long, Category> categoriesOf(Long userId, List<Budget> budgets) {
        return categories.findAll(userId, budgets.stream().map(Budget::getCategoryId).filter(Objects::nonNull).collect(Collectors.toSet()));
    }

    private static BudgetResponse toResponse(Budget budget, Map<Long, Category> categories, PeriodUsage current, List<PeriodUsage> history) {
        Category category = budget.getCategoryId() == null ? null : categories.get(budget.getCategoryId());
        return new BudgetResponse(budget.getId(), budget.getName(),
                category == null ? null
                        : new CategoryRef(category.getId(), category.getName(), category.getIcon(), category.getColor(), category.getStatus()),
                budget.getAmount(), budget.getPeriod(), budget.getStartDate(), budget.getEndDate(), current != null, current, history,
                AppClock.toLocal(budget.getCreatedAt()), AppClock.toLocal(budget.getUpdatedAt()), budget.getVersion());
    }
}
