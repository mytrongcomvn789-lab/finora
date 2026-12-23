package vn.finora.report.controller;

import java.time.Clock;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.report.dto.OverviewResponse;
import vn.finora.report.dto.WalletReportResponse;
import vn.finora.report.service.OverviewService;
import vn.finora.report.service.ReportRange;
import vn.finora.report.service.WalletReportService;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final OverviewService overview;
    private final WalletReportService walletReport;
    private final Clock clock;

    ReportController(OverviewService overview, WalletReportService walletReport, Clock clock) {
        this.overview = overview;
        this.walletReport = walletReport;
        this.clock = clock;
    }

    @GetMapping("/overview")
    OverviewResponse overview(@AuthenticatedUserId Long userId, @RequestParam(defaultValue = "THIS_MONTH") ReportRange range,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return overview.overview(userId, range.resolve(LocalDate.now(clock), from, to));
    }

    @GetMapping("/wallet")
    WalletReportResponse wallet(@AuthenticatedUserId Long userId, @RequestParam Long walletId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return walletReport.report(userId, walletId, ReportRange.custom(from, to));
    }
}
