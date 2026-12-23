package vn.finora.common.time;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DateRangeTest {

    @ParameterizedTest
    @CsvSource({
            "2026-12-21, 2026-12-21, 2026-12-27", // thứ Hai
            "2026-12-27, 2026-12-21, 2026-12-27", // Chủ nhật
            "2027-01-01, 2026-12-28, 2027-01-03"}) // tuần nằm giữa hai năm
    void weekRunsFromMondayToSunday(LocalDate date, LocalDate from, LocalDate to) {
        assertThat(DateRange.weekOf(date)).isEqualTo(new DateRange(from, to));
    }

    @Test
    void monthEndsOnItsLastDay() {
        assertThat(DateRange.month(YearMonth.of(2028, 2))).isEqualTo(new DateRange(LocalDate.of(2028, 2, 1), LocalDate.of(2028, 2, 29)));
    }

    @Test
    void countsBothEnds() {
        LocalDate day = LocalDate.of(2026, 12, 31);
        assertThat(DateRange.day(day).days()).isOne();
        assertThat(new DateRange(day, day.plusDays(1)).days()).isEqualTo(2);
        assertThatThrownBy(() -> new DateRange(day, day.minusDays(1))).isInstanceOf(IllegalArgumentException.class);
    }
}
