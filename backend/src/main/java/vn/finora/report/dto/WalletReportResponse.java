package vn.finora.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import vn.finora.wallet.entity.WalletType;

/** Tổng vào, tổng ra và danh sách bút toán thêm ở G6-8. */
public record WalletReportResponse(WalletSummary wallet, LocalDate from, LocalDate to, BigDecimal openingBalance, BigDecimal closingBalance,
        List<DailyBalance> balanceSeries) {

    public record WalletSummary(Long id, String name, WalletType type) {
    }

    /** Số dư cuối ngày. */
    public record DailyBalance(LocalDate date, BigDecimal balance) {
    }
}
