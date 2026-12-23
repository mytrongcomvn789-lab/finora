package vn.finora.notification.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.finora.user.entity.DateFormat;
import vn.finora.user.entity.NumberFormat;

class NotificationFormatTest {

    @ParameterizedTest
    @CsvSource({
            "DOT_GROUPING, 0.00, 0", "DOT_GROUPING, 999.00, 999", "DOT_GROUPING, 1250000.00, 1.250.000",
            "COMMA_GROUPING, 1250000.00, '1,250,000'", "COMMA_GROUPING, 99999999999999999.00, '99,999,999,999,999,999'"})
    void moneyFollowsTheChosenGrouping(NumberFormat format, BigDecimal amount, String expected) {
        assertThat(new NotificationFormat(DateFormat.DD_MM_YYYY, format).money(amount)).isEqualTo(expected + "\u00A0₫");
    }

    @Test
    void dateFollowsTheChosenOrder() {
        LocalDate date = LocalDate.of(2026, 6, 5);
        assertThat(new NotificationFormat(DateFormat.DD_MM_YYYY, NumberFormat.DOT_GROUPING).date(date)).isEqualTo("05/06/2026");
        assertThat(new NotificationFormat(DateFormat.YYYY_MM_DD, NumberFormat.DOT_GROUPING).date(date)).isEqualTo("2026-06-05");
    }
}
