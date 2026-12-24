package vn.finora.report.service;

import java.math.BigDecimal;
import java.util.List;
import vn.finora.settings.service.UserFormat;

/**
 * Nội dung một báo cáo để ghi ra file, không phụ thuộc loại file.
 *
 * @param shortName tên ngắn, dùng làm tên sheet
 * @param filters bộ lọc đã áp dụng, viết bằng chữ
 * @param rows mỗi dòng có đúng một giá trị cho mỗi cột, kiểu theo {@link Format}; null là ô trống
 * @param totalRow null nếu bảng không có dòng tổng
 */
public record ReportDocument(String title, String shortName, List<Filter> filters, List<Total> totals, List<Column> columns,
        List<List<Object>> rows, List<Object> totalRow, UserFormat format) {

    public record Filter(String label, String value) {
    }

    public record Total(String label, BigDecimal amount) {
    }

    public record Column(String label, Format format) {
    }

    public enum Format {
        /** {@code String} */
        TEXT,
        /** {@code String}, có thể dài */
        LONG_TEXT,
        /** {@code LocalDate} */
        DATE,
        /** {@code LocalDate}, chỉ hiện tháng và năm */
        MONTH,
        /** {@code Long} */
        COUNT,
        /** {@code BigDecimal} */
        MONEY,
        /** {@code BigDecimal}, 35.23 là 35,23% */
        PERCENT;

        boolean isNumber() {
            return this == COUNT || this == MONEY || this == PERCENT;
        }
    }
}
