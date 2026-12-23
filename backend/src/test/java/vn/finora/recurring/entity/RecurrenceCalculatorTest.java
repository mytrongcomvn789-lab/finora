package vn.finora.recurring.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class RecurrenceCalculatorTest {

    /** T-REC-5. */
    @ParameterizedTest
    @CsvSource({
        "2026-06-15, DAILY,   2026-06-15, 2026-06-15",
        "2026-06-15, DAILY,   2026-07-01, 2026-07-01",
        "2026-06-15, WEEKLY,  2026-06-16, 2026-06-22",
        "2026-06-15, WEEKLY,  2026-06-22, 2026-06-22",
        "2026-06-15, MONTHLY, 2020-01-01, 2026-06-15",
        // Ngày 31 về cuối tháng ngắn rồi trở lại 31
        "2026-01-31, MONTHLY, 2026-02-01, 2026-02-28",
        "2026-01-31, MONTHLY, 2026-02-28, 2026-02-28",
        "2026-01-31, MONTHLY, 2026-03-01, 2026-03-31",
        "2026-01-31, MONTHLY, 2026-04-30, 2026-04-30",
        "2026-01-31, MONTHLY, 2028-02-01, 2028-02-29",
        "2026-01-30, MONTHLY, 2026-02-28, 2026-02-28",
        "2026-01-29, MONTHLY, 2026-03-01, 2026-03-29",
        "2026-12-31, MONTHLY, 2027-01-01, 2027-01-31",
        // 29/02 về 28/02 ở năm không nhuận
        "2028-02-29, YEARLY,  2028-03-01, 2029-02-28",
        "2028-02-29, YEARLY,  2029-03-01, 2030-02-28",
        "2028-02-29, YEARLY,  2031-03-01, 2032-02-29",
        "2028-02-29, MONTHLY, 2029-02-01, 2029-02-28",
    })
    void findsTheNextOccurrence(LocalDate start, RecurringFrequency frequency, LocalDate from, LocalDate expected) {
        assertThat(RecurrenceCalculator.nextOnOrAfter(start, frequency, from)).isEqualTo(expected);
    }

    @ParameterizedTest
    @EnumSource
    void steppingOneByOneNeverSkipsOrRepeats(RecurringFrequency frequency) {
        for (LocalDate start : new LocalDate[] {LocalDate.of(2027, 12, 31), LocalDate.of(2028, 2, 29), LocalDate.of(2026, 8, 30)}) {
            LocalDate next = start;
            for (long index : LongStream.range(0, 60).toArray()) {
                assertThat(next).isEqualTo(RecurrenceCalculator.occurrence(start, frequency, index));
                next = RecurrenceCalculator.nextOnOrAfter(start, frequency, next.plusDays(1));
            }
        }
    }

    @Test
    void pendingOccurrenceExpiresAtTheNextOneButWithinSevenDays() {
        assertThat(expiry(RecurringFrequency.DAILY, null)).isEqualTo("2026-06-16");
        assertThat(expiry(RecurringFrequency.WEEKLY, null)).isEqualTo("2026-06-22");
        assertThat(expiry(RecurringFrequency.MONTHLY, null)).isEqualTo("2026-06-22");
        // Kỳ cuối cùng không có kỳ kế tiếp
        assertThat(expiry(RecurringFrequency.DAILY, LocalDate.of(2026, 6, 15))).isEqualTo("2026-06-22");
    }

    private static LocalDate expiry(RecurringFrequency frequency, LocalDate end) {
        LocalDate start = LocalDate.of(2026, 6, 15);
        RecurringTransaction rule = new RecurringTransaction(1L);
        rule.setSchedule(frequency, start, end, start);
        return rule.expiryOf(start);
    }
}
