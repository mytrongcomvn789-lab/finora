package vn.finora.budget.entity;

import java.time.LocalDate;
import java.time.YearMonth;
import vn.finora.common.time.DateRange;

/** Kỳ ngân sách, căn theo lịch. */
public enum BudgetPeriod {

    WEEKLY, MONTHLY, YEARLY, CUSTOM;

    /** Kỳ theo lịch chứa ngày này; {@code CUSTOM} không lặp nên không có. */
    DateRange containing(LocalDate date) {
        return switch (this) {
            case WEEKLY -> DateRange.weekOf(date);
            case MONTHLY -> DateRange.month(YearMonth.from(date));
            case YEARLY -> DateRange.year(date.getYear());
            case CUSTOM -> throw new IllegalStateException("CUSTOM has no calendar period");
        };
    }
}
