package vn.finora.wallet.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import vn.finora.ledger.repository.LockedWallet;

/** Những gì module ví cần ở giao dịch. Module giao dịch cài đặt, để ví không phụ thuộc ngược lại (docs/ARCHITECTURE.md §4.1). */
public interface WalletTransactions {

    /** Số dư đầu kỳ theo ví; ví không có số dư đầu kỳ thì không có trong kết quả. */
    Map<Long, BigDecimal> openingBalances(Long userId, Collection<Long> walletIds);

    /**
     * Tạo, sửa hoặc xoá giao dịch số dư đầu kỳ cho khớp {@code amount}.
     *
     * @param dateIfNew ngày của giao dịch nếu phải tạo mới; khi sửa thì giữ ngày cũ
     * @param locked    ví đang được khoá
     */
    void setOpeningBalance(Long userId, Long walletId, BigDecimal amount, LocalDate dateIfNew, Map<Long, LockedWallet> locked);

    /** Có giao dịch chưa xoá nào ngoài số dư đầu kỳ, dù là ví nguồn hay ví đích. */
    boolean hasTransactions(Long userId, Long walletId);

    /** Xoá vĩnh viễn mọi giao dịch của ví, trước khi xoá ví. */
    void purge(Long userId, Long walletId);
}
