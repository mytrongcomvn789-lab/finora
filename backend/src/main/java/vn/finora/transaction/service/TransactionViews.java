package vn.finora.transaction.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import vn.finora.category.entity.Category;
import vn.finora.category.service.CategoryService;
import vn.finora.common.time.AppClock;
import vn.finora.transaction.dto.TransactionResponse;
import vn.finora.transaction.dto.TransactionResponse.CategoryRef;
import vn.finora.transaction.dto.TransactionResponse.GoalLink;
import vn.finora.transaction.dto.TransactionResponse.WalletRef;
import vn.finora.transaction.entity.Transaction;
import vn.finora.wallet.entity.Wallet;
import vn.finora.wallet.service.WalletService;

/** Ghép tên ví và danh mục vào giao dịch; mỗi loại một truy vấn cho cả danh sách. */
@Component
class TransactionViews {

    private final WalletService wallets;
    private final CategoryService categories;
    private final TransactionGoalLinks goalLinks;

    TransactionViews(WalletService wallets, CategoryService categories, TransactionGoalLinks goalLinks) {
        this.wallets = wallets;
        this.categories = categories;
        this.goalLinks = goalLinks;
    }

    TransactionResponse one(Long userId, Transaction transaction) {
        return all(userId, List.of(transaction)).getFirst();
    }

    List<TransactionResponse> all(Long userId, List<Transaction> transactions) {
        Map<Long, Wallet> walletById = wallets.findAll(userId, transactions.stream()
                .flatMap(t -> Stream.of(t.getWalletId(), t.getToWalletId())).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, Category> categoryById = categories.findAll(userId, transactions.stream()
                .map(Transaction::getCategoryId).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, List<GoalLink>> linksById = goalLinks.findLinks(userId, transactions.stream().map(Transaction::getId).toList());
        return transactions.stream()
                .map(t -> toResponse(t, walletById.get(t.getWalletId()),
                        t.getToWalletId() == null ? null : walletById.get(t.getToWalletId()),
                        t.getCategoryId() == null ? null : categoryById.get(t.getCategoryId()),
                        linksById.getOrDefault(t.getId(), List.of())))
                .toList();
    }

    private static TransactionResponse toResponse(Transaction t, Wallet wallet, Wallet toWallet, Category category, List<GoalLink> links) {
        return new TransactionResponse(t.getId(), t.getType(), toRef(wallet), toRef(toWallet), toRef(category), t.getAmount(),
                t.getTitle(), displayTitle(t, category), t.getNote(), t.getTransactionDate(), t.isOpeningBalance(),
                t.getRecurringTransactionId(), links, AppClock.toLocal(t.getCreatedAt()), AppClock.toLocal(t.getUpdatedAt()),
                AppClock.toLocal(t.getDeletedAt()), t.getVersion());
    }

    private static String displayTitle(Transaction t, Category category) {
        if (t.getTitle() != null) {
            return t.getTitle();
        }
        return switch (t.getType()) {
            case INCOME, EXPENSE -> category.getName();
            case TRANSFER -> "Chuyển tiền";
            case ADJUSTMENT -> "Điều chỉnh số dư";
        };
    }

    private static WalletRef toRef(Wallet wallet) {
        return wallet == null ? null : new WalletRef(wallet.getId(), wallet.getName(), wallet.getType());
    }

    private static CategoryRef toRef(Category category) {
        return category == null ? null
                : new CategoryRef(category.getId(), category.getName(), category.getIcon(), category.getColor(), category.getStatus());
    }
}
