package vn.finora.report.service;

import java.time.LocalDate;
import java.time.YearMonth;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.time.DateRange;

/** Khoảng thời gian chọn trên trang Tổng quan (PRD §5.4). */
public enum ReportRange {

    TODAY, THIS_WEEK, THIS_MONTH, LAST_MONTH, CUSTOM;

    private static final int MAX_YEARS = 5;

    /** @param from chỉ dùng với {@code CUSTOM}, {@code to} cũng vậy */
    public DateRange resolve(LocalDate today, LocalDate from, LocalDate to) {
        return switch (this) {
            case TODAY -> DateRange.day(today);
            case THIS_WEEK -> DateRange.weekOf(today);
            case THIS_MONTH -> DateRange.month(YearMonth.from(today));
            case LAST_MONTH -> DateRange.month(YearMonth.from(today).minusMonths(1));
            case CUSTOM -> custom(from, to);
        };
    }

    /** Khoảng tự chọn cho mọi báo cáo; tối đa 5 năm (PRD A36). */
    public static DateRange custom(LocalDate from, LocalDate to) {
        requireUsable("from", from, "Chọn ngày bắt đầu");
        requireUsable("to", to, "Chọn ngày kết thúc");
        if (from.isAfter(to)) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "to", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        }
        if (!to.isBefore(from.plusYears(MAX_YEARS))) {
            throw ApiException.onField(ErrorCode.REPORT_RANGE_TOO_LARGE, "to", "Chọn khoảng thời gian tối đa " + MAX_YEARS + " năm");
        }
        return new DateRange(from, to);
    }

    /** Năm quá xa vẫn đúng cú pháp ISO nhưng PostgreSQL không lưu được. */
    private static void requireUsable(String field, LocalDate date, String missing) {
        if (date == null) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, field, missing);
        }
        if (date.getYear() < 1 || date.getYear() > 9999) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, field, "Ngày không hợp lệ");
        }
    }
}
