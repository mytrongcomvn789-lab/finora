package vn.finora.budget.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import vn.finora.budget.entity.BudgetPeriod;
import vn.finora.category.entity.CategoryStatus;

/**
 * @param category null là ngân sách tổng
 * @param currentPeriod null khi ngân sách không có hiệu lực vào ngày đang xem
 * @param history chỉ có khi xem một ngân sách, kỳ mới nhất trước
 */
public record BudgetResponse(Long id, String name, CategoryRef category, BigDecimal amount, BudgetPeriod period, LocalDate startDate,
        LocalDate endDate, boolean isActive, PeriodUsage currentPeriod, @JsonInclude(JsonInclude.Include.NON_NULL) List<PeriodUsage> history,
        OffsetDateTime createdAt, OffsetDateTime updatedAt, long version) {

    public record CategoryRef(Long id, String name, String icon, String color, CategoryStatus status) {
    }

    /** @param remaining âm khi đã chi quá ngân sách */
    public record PeriodUsage(LocalDate periodStart, LocalDate periodEnd, BigDecimal spent, BigDecimal remaining, BigDecimal usagePercent,
            BudgetLevel level) {
    }
}
