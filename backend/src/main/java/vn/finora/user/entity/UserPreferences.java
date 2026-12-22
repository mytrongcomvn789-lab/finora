package vn.finora.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

/** Giá trị khởi tạo của các trường là tuỳ chọn mặc định, trùng với DEFAULT trong migration V2. */
@Entity
@Table(name = "user_preferences")
public class UserPreferences {

    @Id
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ThemePreference theme = ThemePreference.SYSTEM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private DateFormat dateFormat = DateFormat.DD_MM_YYYY;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private NumberFormat numberFormat = NumberFormat.DOT_GROUPING;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal budgetWarningThreshold = new BigDecimal("80.00");

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal budgetExceededThreshold = new BigDecimal("100.00");

    private Long defaultWalletId;

    /** Nhóm thông báo → bật/tắt. Nhóm ACCOUNT luôn bật nên không có ở đây. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private Map<String, Boolean> notificationSettings = Map.of("BUDGET", true, "GOAL", true, "RECURRING", true);

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected UserPreferences() {
    }

    public UserPreferences(Long userId) {
        this.userId = userId;
    }

    public void update(ThemePreference theme, DateFormat dateFormat, NumberFormat numberFormat, Long defaultWalletId,
            Map<String, Boolean> notificationSettings) {
        this.theme = theme;
        this.dateFormat = dateFormat;
        this.numberFormat = numberFormat;
        this.defaultWalletId = defaultWalletId;
        this.notificationSettings = notificationSettings;
    }

    public ThemePreference getTheme() {
        return theme;
    }

    public DateFormat getDateFormat() {
        return dateFormat;
    }

    public NumberFormat getNumberFormat() {
        return numberFormat;
    }

    public BigDecimal getBudgetWarningThreshold() {
        return budgetWarningThreshold;
    }

    public BigDecimal getBudgetExceededThreshold() {
        return budgetExceededThreshold;
    }

    public Long getDefaultWalletId() {
        return defaultWalletId;
    }

    public Map<String, Boolean> getNotificationSettings() {
        return notificationSettings;
    }
}
