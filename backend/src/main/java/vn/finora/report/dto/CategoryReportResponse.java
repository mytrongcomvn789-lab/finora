package vn.finora.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import vn.finora.category.entity.CategoryStatus;
import vn.finora.category.entity.CategoryType;

public record CategoryReportResponse(LocalDate from, LocalDate to, CategoryType categoryType, BigDecimal total, List<Item> items) {

    public record Item(Long categoryId, String name, String color, String icon, CategoryStatus status, BigDecimal total, BigDecimal percent,
            long transactionCount) {
    }
}
