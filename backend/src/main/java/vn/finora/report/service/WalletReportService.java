package vn.finora.report.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.common.time.DateRange;
import vn.finora.report.dto.WalletReportResponse;
import vn.finora.report.dto.WalletReportResponse.DailyBalance;
import vn.finora.report.dto.WalletReportResponse.WalletSummary;
import vn.finora.report.service.ReportCalculationService.WalletMovements;
import vn.finora.wallet.dto.WalletResponse;
import vn.finora.wallet.service.WalletService;

/** Biến động số dư của một ví. */
@Service
public class WalletReportService {

    private final ReportCalculationService calculations;
    private final WalletService wallets;

    WalletReportService(ReportCalculationService calculations, WalletService wallets) {
        this.calculations = calculations;
        this.wallets = wallets;
    }

    @Transactional(readOnly = true)
    public WalletReportResponse report(Long userId, Long walletId, DateRange range) {
        WalletResponse wallet = wallets.get(userId, walletId);
        WalletMovements movements = calculations.walletMovements(userId, walletId, range);
        return new WalletReportResponse(new WalletSummary(wallet.id(), wallet.name(), wallet.type()), range.from(), range.to(),
                movements.opening(), movements.closing(),
                movements.days().stream().map(day -> new DailyBalance(day.date(), day.balance())).toList());
    }
}
