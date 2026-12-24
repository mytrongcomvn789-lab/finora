package vn.finora.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import vn.finora.report.service.BucketUnit;

public record CashFlowResponse(LocalDate from, LocalDate to, BucketUnit groupBy, List<Point> series) {

    /** @param cumulativeNet tổng dòng tiền ròng từ đầu khoảng tới hết mốc này */
    public record Point(LocalDate bucket, BigDecimal income, BigDecimal expense, BigDecimal net, BigDecimal cumulativeNet) {
    }
}
