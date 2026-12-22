package vn.finora.transaction.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.ledger.repository.LockedWallet;
import vn.finora.transaction.entity.Transaction;
import vn.finora.transaction.repository.TransactionRepository;
import vn.finora.wallet.service.WalletTransactions;

@Component
@Transactional(propagation = Propagation.MANDATORY)
class WalletTransactionsImpl implements WalletTransactions {

    private final TransactionRepository transactions;
    private final TransactionRecorder recorder;

    WalletTransactionsImpl(TransactionRepository transactions, TransactionRecorder recorder) {
        this.transactions = transactions;
        this.recorder = recorder;
    }

    @Override
    public Map<Long, BigDecimal> openingBalances(Long userId, Collection<Long> walletIds) {
        return transactions.findByUserIdAndOpeningBalanceTrueAndWalletIdIn(userId, walletIds).stream()
                .collect(Collectors.toMap(Transaction::getWalletId, Transaction::getAmount));
    }

    @Override
    public void setOpeningBalance(Long userId, Long walletId, BigDecimal amount, LocalDate dateIfNew, Map<Long, LockedWallet> locked) {
        Transaction existing = transactions.findByUserIdAndOpeningBalanceTrueAndWalletIdIn(userId, List.of(walletId)).stream()
                .findFirst().orElse(null);
        BigDecimal current = existing == null ? BigDecimal.ZERO : existing.getAmount();
        if (current.compareTo(amount) == 0) {
            return;
        }
        TransactionSnapshot before = existing == null ? null : TransactionSnapshot.of(existing);
        if (amount.signum() == 0) {
            recorder.record(userId, existing, before, null, locked);
            transactions.delete(existing);
            return;
        }
        Transaction opening = existing == null ? Transaction.openingBalance(userId, walletId, amount, dateIfNew) : existing;
        opening.setAmount(amount);
        transactions.saveAndFlush(opening);
        recorder.record(userId, opening, before, TransactionSnapshot.of(opening), locked);
    }

    @Override
    public boolean hasTransactions(Long userId, Long walletId) {
        return transactions.existsOnWallet(userId, walletId);
    }

    @Override
    public void purge(Long userId, Long walletId) {
        transactions.purgeWallet(userId, walletId);
    }
}
