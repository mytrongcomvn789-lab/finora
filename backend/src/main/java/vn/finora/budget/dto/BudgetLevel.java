package vn.finora.budget.dto;

import java.math.BigDecimal;

/** Mức cảnh báo ngân sách (PRD §9.5). */
public enum BudgetLevel {

    NORMAL, NEAR_LIMIT, EXCEEDED;

    /** So bằng số tiền chứ không bằng phần trăm đã làm tròn, để 99,999% không bị coi là vượt. */
    public static BudgetLevel of(BigDecimal spent, BigDecimal amount, BigDecimal warningPercent, BigDecimal exceededPercent) {
        BigDecimal scaled = spent.movePointRight(2);
        if (scaled.compareTo(amount.multiply(exceededPercent)) >= 0) {
            return EXCEEDED;
        }
        return scaled.compareTo(amount.multiply(warningPercent)) >= 0 ? NEAR_LIMIT : NORMAL;
    }
}
