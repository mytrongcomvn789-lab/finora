package vn.finora.report.service;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.report.dto.ExportFormat;
import vn.finora.report.dto.ExportReport;

/** Xuất báo cáo ra file. Đọc dữ liệu xong mới ghi file, để không giữ kết nối database trong lúc ghi. */
@Service
public class ReportExportService {

    private final ReportDocuments documents;
    private final XlsxWriter xlsx;
    private final PdfWriter pdf;
    /** Người đang xuất file. Trong bộ nhớ là đủ vì chỉ có một instance backend. */
    private final Set<Long> exporting = ConcurrentHashMap.newKeySet();

    ReportExportService(ReportDocuments documents, XlsxWriter xlsx, PdfWriter pdf) {
        this.documents = documents;
        this.xlsx = xlsx;
        this.pdf = pdf;
    }

    public record ExportedFile(String name, byte[] content) {
    }

    /** Mỗi người chỉ xuất một file tại một thời điểm, để file PDF lớn của một người không chiếm hết hàng chờ. */
    public ExportedFile export(Long userId, ExportFormat format, ExportReport report, ExportCriteria criteria) {
        if (!exporting.add(userId)) {
            throw new ApiException(ErrorCode.EXPORT_IN_PROGRESS);
        }
        try {
            return create(userId, format, report, criteria);
        } finally {
            exporting.remove(userId);
        }
    }

    private ExportedFile create(Long userId, ExportFormat format, ExportReport report, ExportCriteria criteria) {
        ReportDocument document = documents.build(userId, report, criteria);
        byte[] content = switch (format) {
            case XLSX -> xlsx.write(document);
            case PDF -> pdf.write(document);
        };
        return new ExportedFile(fileName(report, criteria.from(), criteria.to()) + "." + slug(format), content);
    }

    /** {@code finora-income-expense-2026-12-01-2026-12-31}; bỏ ngày nào không lọc. */
    private static String fileName(ExportReport report, LocalDate from, LocalDate to) {
        return Stream.of("finora", slug(report), from, to).filter(Objects::nonNull).map(Object::toString).collect(Collectors.joining("-"));
    }

    private static String slug(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
