package vn.finora.budget.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import vn.finora.budget.entity.BudgetPeriod;

/** Nội dung ngân sách, chung cho tạo và sửa. */
public interface BudgetDetails {

    String name();

    Long categoryId();

    BigDecimal amount();

    BudgetPeriod period();

    LocalDate startDate();

    LocalDate endDate();
}
