package vn.finora.report.service;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.common.time.DateRange;
import vn.finora.common.web.PageResponse;
import vn.finora.report.dto.WalletReportResponse;
import vn.finora.report.dto.WalletReportResponse.DailyBalance;
import vn.finora.report.dto.WalletReportResponse.Entry;
import vn.finora.report.dto.WalletReportResponse.WalletSummary;
import vn.finora.report.repository.ReportRepository.WalletEntry;
import vn.finora.report.service.ReportCalculationService.WalletFlow;
import vn.finora.report.service.ReportCalculationService.WalletMovements;
import vn.finora.transaction.dto.TransactionResponse;
import vn.finora.transaction.service.TransactionService;
import vn.finora.wallet.dto.WalletResponse;
import vn.finora.wallet.service.WalletService;

/** Biến động số dư của một ví; tính mọi loại giao dịch. */
@Service
public class WalletReportService {

    private final ReportCalculationService calculations;
    private final WalletService wallets;
    private final TransactionService transactions;

    WalletReportService(ReportCalculationService calculations, WalletService wallets, TransactionService transactions) {
        this.calculations = calculations;
        this.wallets = wallets;
        this.transactions = transactions;
    }

    /** REPEATABLE_READ để các truy vấn cùng thấy một thời điểm, dù có giao dịch vừa được ghi giữa chừng. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public WalletReportResponse report(Long userId, Long walletId, DateRange range, int page, int size) {
        WalletResponse wallet = wallets.get(userId, walletId);
        WalletMovements movements = calculations.walletMovements(userId, walletId, range);
        WalletFlow flow = calculations.walletFlow(userId, walletId, range);
        List<Entry> entries = toEntries(userId, calculations.walletEntries(userId, walletId, range, page, size));
        return new WalletReportResponse(new WalletSummary(wallet.id(), wallet.name(), wallet.type()), range.from(), range.to(),
                movements.opening(), movements.closing(), flow.totalIn(), flow.totalOut(), flow.byType(),
                movements.days().stream().map(day -> new DailyBalance(day.date(), day.balance())).toList(),
                new PageResponse<>(entries, page, size, flow.count(), Math.toIntExact(Math.ceilDiv(flow.count(), (long) size))));
    }

    private List<Entry> toEntries(Long userId, List<WalletEntry> rows) {
        Map<Long, TransactionResponse> byId = transactions.findAll(userId, rows.stream().map(WalletEntry::getId).toList());
        return rows.stream().map(row -> {
            TransactionResponse transaction = byId.get(row.getId());
            return new Entry(row.getId(), row.getDay(), transaction.type(), transaction.displayTitle(), row.getAmount(), row.getBalance());
        }).toList();
    }
}
