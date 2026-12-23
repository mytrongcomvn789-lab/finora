package vn.finora.budget;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.finora.budget.dto.BudgetLevel;
import vn.finora.budget.entity.Budget;
import vn.finora.budget.entity.BudgetPeriod;
import vn.finora.common.time.DateRange;

/** Chia kỳ và mức cảnh báo (T-BUD-2). */
class BudgetTest {

    private static Budget budget(BudgetPeriod period, String start, String end) {
        Budget budget = new Budget(1L);
        budget.setDetails("Thử", null, BigDecimal.ONE, period, LocalDate.parse(start), end == null ? null : LocalDate.parse(end));
        return budget;
    }

    private static DateRange range(String from, String to) {
        return new DateRange(LocalDate.parse(from), LocalDate.parse(to));
    }

    @ParameterizedTest
    @CsvSource({
            "WEEKLY, 2026-12-31, 2026-12-28, 2027-01-03", // tuần nằm giữa hai năm
            "WEEKLY, 2027-01-03, 2026-12-28, 2027-01-03", // Chủ nhật
            "WEEKLY, 2027-01-04, 2027-01-04, 2027-01-10", // thứ Hai
            "MONTHLY, 2028-02-29, 2028-02-01, 2028-02-29",
            "MONTHLY, 2026-12-31, 2026-12-01, 2026-12-31",
            "YEARLY, 2026-12-31, 2026-01-01, 2026-12-31",
            "YEARLY, 2027-01-01, 2027-01-01, 2027-12-31"})
    void periodsFollowTheCalendar(BudgetPeriod period, LocalDate date, LocalDate from, LocalDate to) {
        assertThat(budget(period, "2020-01-01", null).periodAt(date)).contains(new DateRange(from, to));
    }

    @Test
    void firstAndLastPeriodsAreCutToTheBudget() {
        Budget budget = budget(BudgetPeriod.MONTHLY, "2026-05-10", "2026-07-20");
        assertThat(budget.periodAt(LocalDate.parse("2026-05-10"))).contains(range("2026-05-10", "2026-05-31"));
        assertThat(budget.periodAt(LocalDate.parse("2026-06-15"))).contains(range("2026-06-01", "2026-06-30"));
        assertThat(budget.periodAt(LocalDate.parse("2026-07-20"))).contains(range("2026-07-01", "2026-07-20"));
        assertThat(budget.periodAt(LocalDate.parse("2026-05-09"))).isEmpty();
        assertThat(budget.periodAt(LocalDate.parse("2026-07-21"))).isEmpty();
    }

    @Test
    void historyIsNewestFirstAndStopsAtTheStart() {
        Budget budget = budget(BudgetPeriod.MONTHLY, "2026-03-10", null);
        LocalDate today = LocalDate.parse("2026-06-15");
        assertThat(budget.periodsEndedBefore(today, 6))
                .containsExactly(range("2026-05-01", "2026-05-31"), range("2026-04-01", "2026-04-30"), range("2026-03-10", "2026-03-31"));
        assertThat(budget.periodsEndedBefore(today, 1)).containsExactly(range("2026-05-01", "2026-05-31"));
        assertThat(budget.periodsEndedBefore(LocalDate.parse("2026-03-10"), 6)).isEmpty();
        assertThat(budget.periodsEndedBefore(LocalDate.parse("2026-03-09"), 6)).isEmpty();
    }

    @Test
    void endedBudgetStillShowsItsLastPeriod() {
        LocalDate today = LocalDate.parse("2026-06-15");
        assertThat(budget(BudgetPeriod.WEEKLY, "2026-05-01", "2026-05-06").periodsEndedBefore(today, 6))
                .containsExactly(range("2026-05-04", "2026-05-06"), range("2026-05-01", "2026-05-03"));
        Budget trip = budget(BudgetPeriod.CUSTOM, "2026-05-28", "2026-06-03");
        assertThat(trip.periodsEndedBefore(today, 6)).containsExactly(range("2026-05-28", "2026-06-03"));
        assertThat(trip.periodAt(LocalDate.parse("2026-06-01"))).contains(range("2026-05-28", "2026-06-03"));
        assertThat(trip.periodsEndedBefore(LocalDate.parse("2026-06-01"), 6)).isEqualTo(List.of());
    }

    @ParameterizedTest
    @CsvSource({
            "0, NORMAL", "799999, NORMAL", "800000, NEAR_LIMIT", "999999, NEAR_LIMIT", "1000000, EXCEEDED", "5000000, EXCEEDED"})
    void levelChangesExactlyAtTheThresholds(String spent, BudgetLevel level) {
        assertThat(BudgetLevel.of(new BigDecimal(spent + ".00"), new BigDecimal("1000000.00"), new BigDecimal("80.00"), new BigDecimal("100.00")))
                .isEqualTo(level);
    }

    @Test
    void almostFullIsNotExceededEvenIfItRoundsTo100Percent() {
        assertThat(BudgetLevel.of(new BigDecimal("99999999"), new BigDecimal("100000000"), new BigDecimal("80"), new BigDecimal("100")))
                .isEqualTo(BudgetLevel.NEAR_LIMIT);
    }
}
