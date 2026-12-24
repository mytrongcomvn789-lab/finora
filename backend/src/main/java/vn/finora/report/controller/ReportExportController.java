package vn.finora.report.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.category.entity.CategoryType;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.common.security.ClientIpResolver;
import vn.finora.common.security.RateLimiter;
import vn.finora.report.dto.ExportFormat;
import vn.finora.report.dto.ExportReport;
import vn.finora.report.service.BucketUnit;
import vn.finora.report.service.ExportCriteria;
import vn.finora.report.service.ReportExportService;
import vn.finora.report.service.ReportExportService.ExportedFile;
import vn.finora.transaction.dto.TransactionFilter;
import vn.finora.transaction.entity.TransactionType;

/** Nhận đúng tham số lọc của báo cáo tương ứng; tham số không thuộc báo cáo đó thì bỏ qua. */
@RestController
@RequestMapping("/api/v1/reports/export")
public class ReportExportController {

    private static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ReportExportService exports;
    private final RateLimiter rateLimiter;
    private final ClientIpResolver clientIps;

    ReportExportController(ReportExportService exports, RateLimiter rateLimiter, ClientIpResolver clientIps) {
        this.exports = exports;
        this.rateLimiter = rateLimiter;
        this.clientIps = clientIps;
    }

    @GetMapping
    ResponseEntity<byte[]> export(@AuthenticatedUserId Long userId, @RequestParam ExportFormat format, @RequestParam ExportReport report,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "") Set<Long> walletId,
            @RequestParam(defaultValue = "") Set<Long> categoryId,
            @RequestParam(defaultValue = "") Set<TransactionType> type,
            @RequestParam(required = false) CategoryType categoryType,
            @RequestParam(required = false) BucketUnit groupBy,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) @Size(max = 100, message = "Tối đa {max} ký tự") String q,
            @ParameterObject @SortDefault(sort = "transactionDate", direction = Sort.Direction.DESC) Sort sort,
            HttpServletRequest request) {
        if (report == ExportReport.TRANSACTIONS && walletId.size() > 1) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "walletId", "Danh sách giao dịch chỉ lọc được theo một ví");
        }
        rateLimiter.checkExport(clientIps.resolve(request), userId);
        Long wallet = walletId.isEmpty() ? null : walletId.iterator().next();
        TransactionFilter transactions = new TransactionFilter(from, to, type, wallet, categoryId, minAmount, maxAmount, q);
        ExportedFile file = exports.export(userId, format, report,
                new ExportCriteria(from, to, walletId, categoryType, groupBy, transactions, TransactionFilter.checkSort(sort)));
        return ResponseEntity.ok()
                .contentType(format == ExportFormat.PDF ? MediaType.APPLICATION_PDF : XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.name()).build().toString())
                .body(file.content());
    }
}
