package vn.finora.transaction.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import vn.finora.ledger.service.Posting;
import vn.finora.transaction.dto.TransactionInput;
import vn.finora.transaction.entity.Transaction;
import vn.finora.transaction.entity.TransactionType;

/** Phần của giao dịch có ảnh hưởng tới tiền. */
public record TransactionSnapshot(TransactionType type, Long walletId, Long toWalletId, Long categoryId, BigDecimal amount,
        LocalDate transactionDate) {

    static TransactionSnapshot of(Transaction transaction) {
        return new TransactionSnapshot(transaction.getType(), transaction.getWalletId(), transaction.getToWalletId(),
                transaction.getCategoryId(), transaction.getAmount(), transaction.getTransactionDate());
    }

    static TransactionSnapshot of(TransactionInput input) {
        return new TransactionSnapshot(input.type(), input.walletId(), input.toWalletId(), input.categoryId(), input.amount(),
                input.transactionDate());
    }

    public List<Long> walletIds() {
        return Stream.of(walletId, toWalletId).filter(id -> id != null).toList();
    }

    /** Giao dịch làm số dư ví này tăng (dương) hay giảm (âm) bao nhiêu; 0 nếu không chạm ví. */
    public BigDecimal effectOn(Long walletId) {
        return postings().stream().filter(posting -> posting.walletId().equals(walletId)).map(Posting::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Bút toán sinh ra từ giao dịch (docs/ARCHITECTURE.md §6.1). */
    List<Posting> postings() {
        return switch (type) {
            case INCOME, ADJUSTMENT -> List.of(new Posting(walletId, amount));
            case EXPENSE -> List.of(new Posting(walletId, amount.negate()));
            case TRANSFER -> List.of(new Posting(walletId, amount.negate()), new Posting(toWalletId, amount));
        };
    }
}
