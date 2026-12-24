package vn.finora.report.service;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder.FontStyle;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.openhtmltopdf.util.XRLog;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Level;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;
import vn.finora.report.service.ReportDocument.Column;
import vn.finora.report.service.ReportDocument.Format;
import vn.finora.settings.service.UserFormat;

/** Ghi báo cáo ra PDF: mẫu {@code templates/report/report.html} → openhtmltopdf. */
@Component
class PdfWriter {

    private static final String FONT = "Be Vietnam Pro";
    /** Thay cho ký tự font không có, như biểu tượng cảm xúc. */
    private static final String NO_GLYPH = "?";
    private static final int MAX_PORTRAIT_COLUMNS = 5;
    /**
     * Ký tự điều khiển không được phép trong XML, để nguyên thì không tạo được file. Bỏ cả các ký tự vô hình đi kèm
     * biểu tượng cảm xúc, vì mỗi ký tự sẽ thành một dấu hỏi.
     */
    private static final Pattern UNPRINTABLE =
            Pattern.compile("[^\\t\\n\\r\\x{20}-\\x{D7FF}\\x{E000}-\\x{FFFD}\\x{10000}-\\x{10FFFF}]|[\\x{200B}-\\x{200D}\\x{FE00}-\\x{FE0F}]");

    /** Dàn trang 10.000 dòng cần khoảng 300 MB bộ nhớ, nên mỗi lúc chỉ tạo một file. */
    private final ReentrantLock oneAtATime = new ReentrantLock(true);
    private final ITemplateEngine templates;

    PdfWriter(ITemplateEngine templates) {
        this.templates = templates;
        // Thư viện có bộ ghi log riêng, không theo cấu hình của app; mặc định mỗi file ghi vài dòng INFO
        XRLog.listRegisteredLoggers().forEach(logger -> XRLog.setLevel(logger, Level.WARNING));
    }

    byte[] write(ReportDocument document) {
        oneAtATime.lock();
        try {
            return render(document);
        } finally {
            oneAtATime.unlock();
        }
    }

    private byte[] render(ReportDocument document) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFont(() -> font("BeVietnamPro-Regular.ttf"), FONT, 400, FontStyle.NORMAL, true);
            builder.useFont(() -> font("BeVietnamPro-SemiBold.ttf"), FONT, 600, FontStyle.NORMAL, true);
            builder.useReplacementText(NO_GLYPH);
            builder.withHtmlContent(html(document), null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static InputStream font(String name) {
        try {
            return new ClassPathResource("fonts/" + name).getInputStream();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String html(ReportDocument document) {
        List<Column> columns = document.columns();
        UserFormat format = document.format();
        Context context = new Context(Locale.of("vi"));
        context.setVariable("title", clean(document.title()));
        context.setVariable("wide", columns.size() > MAX_PORTRAIT_COLUMNS);
        context.setVariable("filters", document.filters().stream().map(f -> clean(f.label() + ": " + f.value())).toList());
        context.setVariable("totals", document.totals().stream().map(t -> List.of(clean(t.label()), format.money(t.amount()))).toList());
        context.setVariable("labels", columns.stream().map(Column::label).toList());
        context.setVariable("classes", columns.stream().map(c -> cssClass(c.format())).toList());
        context.setVariable("widths", widths(columns));
        context.setVariable("rows", document.rows().stream().map(row -> cells(row, columns, format)).toList());
        context.setVariable("totalRow", document.totalRow() == null ? null : totalRow(document.totalRow(), columns, format));
        return templates.process("report/report", context);
    }

    private static String cssClass(Format format) {
        return format.isNumber() ? "number" : format == Format.DATE || format == Format.MONTH ? "date" : "text";
    }

    private static List<String> totalRow(List<Object> values, List<Column> columns, UserFormat format) {
        List<String> cells = cells(values, columns, format);
        cells.set(0, "Tổng");
        return cells;
    }

    private static List<String> cells(List<Object> values, List<Column> columns, UserFormat format) {
        List<String> cells = new ArrayList<>(columns.size());
        for (int i = 0; i < columns.size(); i++) {
            cells.add(values.get(i) == null ? "" : cell(values.get(i), columns.get(i).format(), format));
        }
        return cells;
    }

    private static String cell(Object value, Format type, UserFormat format) {
        return switch (type) {
            case TEXT, LONG_TEXT -> clean((String) value);
            case DATE -> format.date((LocalDate) value);
            case MONTH -> format.month((LocalDate) value);
            case COUNT -> format.number(BigDecimal.valueOf((Long) value));
            case MONEY -> format.number((BigDecimal) value);
            case PERCENT -> format.number((BigDecimal) value) + "%";
        };
    }

    /** Chữ gõ trên máy Mac có thể tách rời dấu ("e" + "̂"); ghép lại để font vẽ đúng một ký tự. */
    private static String clean(String text) {
        return Normalizer.normalize(UNPRINTABLE.matcher(text).replaceAll(""), Normalizer.Form.NFC);
    }

    /** Chia bề ngang theo tỷ lệ độ dài thường gặp của từng kiểu cột. */
    private static List<String> widths(List<Column> columns) {
        int sum = columns.stream().mapToInt(c -> weight(c.format())).sum();
        return columns.stream().map(c -> String.format(Locale.ROOT, "%.2f%%", 100.0 * weight(c.format()) / sum)).toList();
    }

    private static int weight(Format format) {
        return switch (format) {
            case LONG_TEXT -> 30;
            case MONEY -> 18;
            case TEXT -> 15;
            case COUNT, PERCENT -> 13;
            case DATE, MONTH -> 13;
        };
    }
}
