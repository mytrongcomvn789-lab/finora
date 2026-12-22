package vn.finora.common.time;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import vn.finora.support.MutableClock;

class AppClockTest {

    @Test
    void usesVietnamTimeZone() {
        assertThat(new AppClock().clock().getZone()).isEqualTo(AppClock.ZONE);
    }

    @Test
    void todayChangesAtVietnamMidnightNotUtcMidnight() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-31T16:59:59Z"));
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2026, 12, 31));

        clock.advance(Duration.ofSeconds(1));
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2027, 1, 1));
    }
}
