package vn.finora.report.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Component;
import vn.finora.report.service.ReportDocument.Column;
import vn.finora.report.service.ReportDocument.Filter;
import vn.finora.report.service.ReportDocument.Format;
import vn.finora.report.service.ReportDocument.Total;
import vn.finora.user.entity.DateFormat;

/** Ghi báo cáo ra Excel. Ô chữ luôn là kiểu chuỗi, nên tên giao dịch như {@code =1+1} không bị chạy như công thức. */
@Component
class XlsxWriter {

    /** Excel chỉ giữ đúng 15 chữ số; số dài hơn ghi bằng chữ để không sai số. */
    private static final int EXCEL_DIGITS = 15;
    private static final int FIRST_COLUMN_WIDTH = 28;

    byte[] write(ReportDocument document) {
        try (SXSSFWorkbook workbook = new SXSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            fill(workbook, document);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void fill(Workbook workbook, ReportDocument document) {
        Sheet sheet = workbook.createSheet(document.shortName());
        Styles styles = new Styles(workbook, document.format().dateFormat());
        List<Column> columns = document.columns();
        for (int i = 0; i < columns.size(); i++) {
            int characters = width(columns.get(i).format());
            // Cột đầu còn chứa nhãn của các tổng ở trên bảng
            sheet.setColumnWidth(i, (i == 0 ? Math.max(characters, FIRST_COLUMN_WIDTH) : characters) * 256);
        }

        int next = 0;
        text(sheet.createRow(next++), 0, document.title(), styles.title);
        for (Filter filter : document.filters()) {
            text(sheet.createRow(next++), 0, filter.label() + ": " + filter.value(), styles.plain);
        }
        next++;
        for (Total total : document.totals()) {
            Row row = sheet.createRow(next++);
            text(row, 0, total.label(), styles.bold);
            value(row, 1, total.amount(), Format.MONEY, styles.boldBody);
        }
        next += document.totals().isEmpty() ? 0 : 1;

        Row header = sheet.createRow(next++);
        for (int i = 0; i < columns.size(); i++) {
            text(header, i, columns.get(i).label(), isNumber(columns.get(i).format()) ? styles.numberHeader : styles.header);
        }
        sheet.createFreezePane(0, next);
        for (List<Object> values : document.rows()) {
            row(sheet.createRow(next++), values, columns, styles.body);
        }
        if (document.totalRow() != null) {
            Row row = sheet.createRow(next);
            row(row, document.totalRow(), columns, styles.boldBody);
            text(row, 0, "Tổng", styles.bold);
        }
    }

    private static void row(Row row, List<Object> values, List<Column> columns, Map<Format, CellStyle> styles) {
        for (int i = 0; i < columns.size(); i++) {
            if (values.get(i) != null) {
                value(row, i, values.get(i), columns.get(i).format(), styles);
            }
        }
    }

    private static void value(Row row, int column, Object value, Format format, Map<Format, CellStyle> styles) {
        Cell cell = row.createCell(column);
        cell.setCellStyle(styles.get(format));
        switch (format) {
            case TEXT, LONG_TEXT -> cell.setCellValue((String) value);
            case DATE, MONTH -> cell.setCellValue((LocalDate) value);
            case COUNT -> number(cell, BigDecimal.valueOf((Long) value));
            case MONEY -> number(cell, (BigDecimal) value);
            case PERCENT -> number(cell, ((BigDecimal) value).movePointLeft(2));
        }
    }

    /** Excel chỉ có kiểu double. Đây là nơi duy nhất đổi sang double, chỉ để ghi file, không tính toán gì trên đó. */
    private static void number(Cell cell, BigDecimal number) {
        if (number.stripTrailingZeros().precision() > EXCEL_DIGITS) {
            cell.setCellValue(number.stripTrailingZeros().toPlainString());
        } else {
            cell.setCellValue(number.doubleValue());
        }
    }

    private static void text(Row row, int column, String text, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellStyle(style);
        cell.setCellValue(text);
    }

    private static boolean isNumber(Format format) {
        return format == Format.COUNT || format == Format.MONEY || format == Format.PERCENT;
    }

    /** Tính bằng số ký tự. */
    private static int width(Format format) {
        return switch (format) {
            case LONG_TEXT -> 36;
            case TEXT, MONEY -> 22;
            case DATE, MONTH, COUNT, PERCENT -> 18;
        };
    }

    private static final class Styles {

        private final CellStyle title;
        private final CellStyle plain;
        private final CellStyle bold;
        private final CellStyle header;
        private final CellStyle numberHeader;
        private final Map<Format, CellStyle> body;
        private final Map<Format, CellStyle> boldBody;

        Styles(Workbook workbook, DateFormat dates) {
            Font boldFont = workbook.createFont();
            boldFont.setBold(true);
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            plain = workbook.createCellStyle();
            title = withFont(workbook, titleFont);
            bold = withFont(workbook, boldFont);
            header = withFont(workbook, boldFont);
            header.setBorderBottom(BorderStyle.THIN);
            numberHeader = withFont(workbook, boldFont);
            numberHeader.setBorderBottom(BorderStyle.THIN);
            numberHeader.setAlignment(HorizontalAlignment.RIGHT);
            body = byFormat(workbook, dates, null);
            boldBody = byFormat(workbook, dates, boldFont);
        }

        private static CellStyle withFont(Workbook workbook, Font font) {
            CellStyle style = workbook.createCellStyle();
            style.setFont(font);
            return style;
        }

        private static Map<Format, CellStyle> byFormat(Workbook workbook, DateFormat dates, Font font) {
            boolean dayFirst = dates == DateFormat.DD_MM_YYYY;
            Map<Format, CellStyle> styles = new EnumMap<>(Format.class);
            for (Format format : Format.values()) {
                CellStyle style = workbook.createCellStyle();
                if (font != null) {
                    style.setFont(font);
                }
                style.setVerticalAlignment(VerticalAlignment.TOP);
                style.setWrapText(format == Format.LONG_TEXT);
                if (isNumber(format)) {
                    style.setAlignment(HorizontalAlignment.RIGHT);
                } else if (format == Format.DATE || format == Format.MONTH) {
                    style.setAlignment(HorizontalAlignment.LEFT);
                }
                style.setDataFormat(workbook.createDataFormat().getFormat(switch (format) {
                    case TEXT, LONG_TEXT -> "@";
                    case DATE -> dayFirst ? "dd/mm/yyyy" : "yyyy-mm-dd";
                    case MONTH -> dayFirst ? "mm/yyyy" : "yyyy-mm";
                    case COUNT, MONEY -> "#,##0";
                    case PERCENT -> "0.00%";
                }));
                styles.put(format, style);
            }
            return styles;
        }
    }
}
