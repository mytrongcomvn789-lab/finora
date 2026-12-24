package vn.finora.report.service;

import java.time.LocalDate;
import java.util.Locale;
import vn.finora.common.time.DateRange;

/** Đơn vị gộp số liệu theo thời gian. */
public enum BucketUnit {

    DAY, WEEK, MONTH;

    private static final int MAX_DAILY_BUCKETS = 62;

    /** Theo ngày cho khoảng tới hai tháng, dài hơn thì theo tháng để biểu đồ không quá dày. */
    public static BucketUnit fitting(DateRange range) {
        return range.days() <= MAX_DAILY_BUCKETS ? DAY : MONTH;
    }

    /** @param chosen null khi người dùng không chọn */
    public static BucketUnit orFitting(BucketUnit chosen, DateRange range) {
        return chosen == null ? fitting(range) : chosen;
    }

    LocalDate startOf(LocalDate date) {
        return switch (this) {
            case DAY -> date;
            case WEEK -> DateRange.weekOf(date).from();
            case MONTH -> date.withDayOfMonth(1);
        };
    }

    LocalDate next(LocalDate bucket) {
        return switch (this) {
            case DAY -> bucket.plusDays(1);
            case WEEK -> bucket.plusWeeks(1);
            case MONTH -> bucket.plusMonths(1);
        };
    }

    /** Tên đơn vị cho {@code date_trunc} của PostgreSQL; tuần ở đó cũng bắt đầu thứ Hai. */
    String sqlName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
