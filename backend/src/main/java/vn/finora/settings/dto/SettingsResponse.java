package vn.finora.settings.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.Map;
import vn.finora.common.time.AppClock;
import vn.finora.user.entity.DateFormat;
import vn.finora.user.entity.NumberFormat;
import vn.finora.user.entity.ThemePreference;
import vn.finora.user.entity.UserPreferences;

public record SettingsResponse(
        ThemePreference theme,
        DateFormat dateFormat,
        NumberFormat numberFormat,
        Long defaultWalletId,
        Notifications notifications,
        BigDecimal budgetWarningThreshold,
        BigDecimal budgetExceededThreshold,
        String currency,
        String language,
        String timeZone) {

    public record Notifications(
            @JsonProperty("BUDGET") boolean budget,
            @JsonProperty("GOAL") boolean goal,
            @JsonProperty("RECURRING") boolean recurring,
            @JsonProperty("ACCOUNT") boolean account) {
    }

    public static SettingsResponse of(UserPreferences preferences) {
        Map<String, Boolean> groups = preferences.getNotificationSettings();
        return new SettingsResponse(preferences.getTheme(), preferences.getDateFormat(), preferences.getNumberFormat(),
                preferences.getDefaultWalletId(),
                new Notifications(groups.getOrDefault("BUDGET", true), groups.getOrDefault("GOAL", true),
                        groups.getOrDefault("RECURRING", true), true),
                preferences.getBudgetWarningThreshold(), preferences.getBudgetExceededThreshold(),
                "VND", "vi", AppClock.ZONE.getId());
    }
}
