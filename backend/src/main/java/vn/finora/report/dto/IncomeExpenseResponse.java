package vn.finora.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import vn.finora.report.service.BucketUnit;

public record IncomeExpenseResponse(LocalDate from, LocalDate to, BucketUnit groupBy, BigDecimal totalIncome, BigDecimal totalExpense,
        BigDecimal netCashFlow, List<Point> series) {

    public record Point(LocalDate bucket, BigDecimal income, BigDecimal expense, BigDecimal net) {
    }
}
