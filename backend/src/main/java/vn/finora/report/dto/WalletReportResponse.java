package vn.finora.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import vn.finora.common.web.PageResponse;
import vn.finora.transaction.entity.TransactionType;
import vn.finora.wallet.entity.WalletType;

/** @param byType tổng có dấu theo bút toán của ví này */
public record WalletReportResponse(WalletSummary wallet, LocalDate from, LocalDate to, BigDecimal openingBalance, BigDecimal closingBalance,
        BigDecimal totalIn, BigDecimal totalOut, Map<TransactionType, BigDecimal> byType, List<DailyBalance> balanceSeries,
        PageResponse<Entry> entries) {

    public record WalletSummary(Long id, String name, WalletType type) {
    }

    /** Số dư cuối ngày. */
    public record DailyBalance(LocalDate date, BigDecimal balance) {
    }

    /** @param amount có dấu: âm là tiền ra khỏi ví */
    public record Entry(Long transactionId, LocalDate date, TransactionType type, String displayTitle, BigDecimal amount, BigDecimal balanceAfter) {
    }
}
