package vn.finora.recurring.entity;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Tính ngày của các kỳ. Luôn tính từ ngày bắt đầu chứ không cộng dồn, nên ngày 31 rơi về cuối tháng ngắn
 * rồi trở lại 31 ở tháng dài; 29/02 cũng vậy (docs/ARCHITECTURE.md §7.2).
 */
public final class RecurrenceCalculator {

    private RecurrenceCalculator() {
    }

    /** Kỳ thứ {@code index}, tính từ 0. */
    static LocalDate occurrence(LocalDate start, RecurringFrequency frequency, long index) {
        return start.plus(index, unit(frequency));
    }

    /** Kỳ đầu tiên không trước {@code date}. */
    public static LocalDate nextOnOrAfter(LocalDate start, RecurringFrequency frequency, LocalDate date) {
        long index = Math.max(0, unit(frequency).between(start, date));
        LocalDate next = occurrence(start, frequency, index);
        while (next.isBefore(date)) {
            next = occurrence(start, frequency, ++index);
        }
        return next;
    }

    private static ChronoUnit unit(RecurringFrequency frequency) {
        return switch (frequency) {
            case DAILY -> ChronoUnit.DAYS;
            case WEEKLY -> ChronoUnit.WEEKS;
            case MONTHLY -> ChronoUnit.MONTHS;
            case YEARLY -> ChronoUnit.YEARS;
        };
    }
}
