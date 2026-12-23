package vn.finora.savings.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ContributionTitleTest {

    private static final String PREFIX = "Góp tiết kiệm: ";

    @Test
    void keepsShortNames() {
        assertThat(ContributionService.title(PREFIX, "Du lịch")).isEqualTo("Góp tiết kiệm: Du lịch");
        String exact = "a".repeat(100 - PREFIX.length());
        assertThat(ContributionService.title(PREFIX, exact)).isEqualTo(PREFIX + exact);
    }

    @Test
    void shortensLongNamesWithoutSplittingAnEmoji() {
        assertThat(ContributionService.title(PREFIX, "a".repeat(100))).hasSize(100).endsWith("a…");
        String emoji = ContributionService.title(PREFIX, "a".repeat(99 - PREFIX.length() - 1) + "😀" + "a".repeat(20));
        assertThat(emoji).hasSize(99).endsWith("a…");
    }
}
