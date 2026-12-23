package vn.finora.report.service;

import java.time.LocalDate;
import vn.finora.common.time.DateRange;

/** Đơn vị gộp số liệu theo thời gian. */
public enum BucketUnit {

    DAY, MONTH;

    private static final int MAX_DAILY_BUCKETS = 62;

    /** Theo ngày cho khoảng tới hai tháng, dài hơn thì theo tháng để biểu đồ không quá dày. */
    public static BucketUnit fitting(DateRange range) {
        return range.days() <= MAX_DAILY_BUCKETS ? DAY : MONTH;
    }

    LocalDate startOf(LocalDate date) {
        return this == DAY ? date : date.withDayOfMonth(1);
    }

    LocalDate next(LocalDate bucket) {
        return this == DAY ? bucket.plusDays(1) : bucket.plusMonths(1);
    }

    /** Tên đơn vị cho {@code date_trunc} của PostgreSQL. */
    String sqlName() {
        return this == DAY ? "day" : "month";
    }
}
