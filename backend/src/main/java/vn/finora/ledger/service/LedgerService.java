package vn.finora.ledger.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.ledger.entity.LedgerEntry;
import vn.finora.ledger.repository.LedgerRepository;
import vn.finora.ledger.repository.LockedWallet;

/**
 * Nơi duy nhất ghi {@code ledger_entries} và {@code wallets.current_balance} (docs/ARCHITECTURE.md §6).
 * Luôn chạy trong transaction của nghiệp vụ gọi nó.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class LedgerService {

    private final LedgerRepository entries;

    LedgerService(LedgerRepository entries) {
        this.entries = entries;
    }

    /** Khoá các ví của người dùng tới hết transaction. Ví không tồn tại hoặc của người khác không có trong kết quả. */
    public Map<Long, LockedWallet> lockWallets(Long userId, Collection<Long> walletIds) {
        return entries.lockWallets(userId, new TreeSet<>(walletIds)).stream()
                .collect(Collectors.toMap(LockedWallet::getId, Function.identity()));
    }

    /**
     * Thay toàn bộ bút toán của một giao dịch và cập nhật số dư theo phần chênh lệch.
     * Danh sách rỗng nghĩa là gỡ giao dịch khỏi sổ cái.
     *
     * @param locked kết quả của {@link #lockWallets}, phải gồm mọi ví ở bút toán cũ và mới
     */
    public void replaceEntries(Long userId, Long transactionId, LocalDate date, List<Posting> postings, Map<Long, LockedWallet> locked) {
        List<LedgerEntry> old = entries.findByUserIdAndTransactionId(userId, transactionId);
        Map<Long, BigDecimal> deltas = new TreeMap<>();
        old.forEach(entry -> deltas.merge(entry.getWalletId(), entry.getAmount().negate(), BigDecimal::add));
        postings.forEach(posting -> deltas.merge(posting.walletId(), posting.amount(), BigDecimal::add));

        // Kiểm tra trước khi ghi, để lỗi nghiệp vụ không bị ràng buộc của database chặn trước
        deltas.forEach((walletId, delta) -> requireAllowed(locked.get(walletId), walletId, delta));

        entries.deleteAllInBatch(old);
        entries.saveAll(postings.stream()
                .map(posting -> new LedgerEntry(userId, transactionId, posting.walletId(), posting.amount(), date))
                .toList());
        deltas.forEach((walletId, delta) -> {
            if (delta.signum() != 0 && entries.addToBalance(userId, walletId, delta) != 1) {
                throw new IllegalStateException("Không cập nhật được số dư ví " + walletId);
            }
        });
    }

    private static void requireAllowed(LockedWallet wallet, Long walletId, BigDecimal delta) {
        if (wallet == null) {
            throw new IllegalStateException("Ví " + walletId + " chưa được khoá");
        }
        if (wallet.isSavings() && wallet.getCurrentBalance().add(delta).signum() < 0) {
            throw new ApiException(ErrorCode.SAVINGS_BALANCE_NEGATIVE, "Thao tác này làm số dư ví tiết kiệm bị âm.");
        }
    }
}
