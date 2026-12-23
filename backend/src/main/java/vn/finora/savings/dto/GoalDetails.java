package vn.finora.savings.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Phần nội dung chung của request tạo và sửa mục tiêu. */
public interface GoalDetails {

    String name();

    String description();

    BigDecimal targetAmount();

    LocalDate startDate();

    LocalDate targetDate();
}
