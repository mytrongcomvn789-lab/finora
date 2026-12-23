package vn.finora.wallet.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.time.AppClock;
import vn.finora.common.web.StatusFilter;
import vn.finora.ledger.repository.LockedWallet;
import vn.finora.ledger.service.LedgerService;
import vn.finora.user.service.UserService;
import vn.finora.wallet.dto.CreateWalletRequest;
import vn.finora.wallet.dto.UpdateWalletRequest;
import vn.finora.wallet.dto.WalletListResponse;
import vn.finora.wallet.dto.WalletResponse;
import vn.finora.wallet.entity.Wallet;
import vn.finora.wallet.entity.WalletStatus;
import vn.finora.wallet.entity.WalletType;
import vn.finora.wallet.repository.WalletRepository;

/** Mọi thao tác ghi đều khoá ví trước rồi mới đọc, nên luôn thấy dữ liệu mới nhất và không đè lên giao dịch chạy cùng lúc. */
@Service
public class WalletService {

    private final WalletRepository wallets;
    private final WalletTransactions transactions;
    private final WalletGoals goals;
    private final WalletRecurring recurring;
    private final LedgerService ledger;
    private final UserService users;
    private final EntityManager entities;
    private final Clock clock;

    WalletService(WalletRepository wallets, WalletTransactions transactions, WalletGoals goals, WalletRecurring recurring,
            LedgerService ledger, UserService users, EntityManager entities, Clock clock) {
        this.wallets = wallets;
        this.transactions = transactions;
        this.goals = goals;
        this.recurring = recurring;
        this.ledger = ledger;
        this.users = users;
        this.entities = entities;
        this.clock = clock;
    }

    /** Ví theo id; ví của người khác không có trong kết quả. */
    @Transactional(readOnly = true)
    public Map<Long, Wallet> findAll(Long userId, Collection<Long> ids) {
        return wallets.findByUserIdAndIdIn(userId, ids).stream().collect(Collectors.toMap(Wallet::getId, Function.identity()));
    }

    @Transactional(readOnly = true)
    public WalletListResponse list(Long userId, StatusFilter status, Set<WalletType> types) {
        List<Wallet> found = wallets.findByUserIdOrderByStatusAscCreatedAtAscIdAsc(userId).stream()
                .filter(wallet -> status.accepts(wallet.getStatus()) && (types.isEmpty() || types.contains(wallet.getType())))
                .toList();
        List<Long> ids = found.stream().map(Wallet::getId).toList();
        Map<Long, BigDecimal> opening = transactions.openingBalances(userId, ids);
        Map<Long, Long> linkedGoals = goals.findLinked(userId, ids);
        return new WalletListResponse(
                found.stream().map(wallet -> WalletResponse.of(wallet, opening.getOrDefault(wallet.getId(), BigDecimal.ZERO),
                        linkedGoals.get(wallet.getId()))).toList(),
                totalBalance(userId));
    }

    /** Tổng số dư các ví đang hoạt động. */
    @Transactional(readOnly = true)
    public BigDecimal totalBalance(Long userId) {
        return wallets.totalActiveBalance(userId);
    }

    /** Các ví đang hoạt động có số dư âm, để cảnh báo. */
    @Transactional(readOnly = true)
    public List<Wallet> findNegative(Long userId) {
        return wallets.findActiveNegative(userId);
    }

    @Transactional(readOnly = true)
    public WalletResponse get(Long userId, Long id) {
        return respond(userId, find(userId, id));
    }

    @Transactional
    public WalletResponse create(Long userId, CreateWalletRequest request) {
        requireSavingsNotNegative(request.type(), request.initialBalance());
        Wallet wallet = wallets.saveAndFlush(new Wallet(userId, request.name(), request.type(), request.description()));
        transactions.setOpeningBalance(userId, wallet.getId(), request.initialBalance(), LocalDate.now(clock), lock(userId, wallet.getId()));
        entities.refresh(wallet);
        return respond(userId, wallet);
    }

    @Transactional
    public WalletResponse update(Long userId, Long id, UpdateWalletRequest request) {
        Map<Long, LockedWallet> locked = lock(userId, id);
        Wallet wallet = find(userId, id);
        if (wallet.getVersion() != request.version()) {
            throw ApiException.changedElsewhere();
        }
        if (request.type() != wallet.getType() && linkedGoal(userId, id) != null) {
            throw ApiException.onField(ErrorCode.WALLET_TYPE_CHANGE_NOT_ALLOWED, "type", ErrorCode.WALLET_TYPE_CHANGE_NOT_ALLOWED.title());
        }
        BigDecimal oldOpening = openingBalance(userId, id);
        BigDecimal newOpening = request.initialBalance();
        requireSavingsNotNegative(request.type(), wallet.getCurrentBalance().subtract(oldOpening).add(newOpening));

        // Số dư chỉ được âm trong lúc ví không phải ví tiết kiệm, nên thứ tự ghi tuỳ theo loại mới
        boolean openingFirst = request.type() == WalletType.SAVINGS;
        LocalDate created = AppClock.toLocal(wallet.getCreatedAt()).toLocalDate();
        if (openingFirst) {
            transactions.setOpeningBalance(userId, id, newOpening, created, locked);
        }
        wallet.setDetails(request.name(), request.type(), request.description());
        wallets.saveAndFlush(wallet);
        if (!openingFirst) {
            transactions.setOpeningBalance(userId, id, newOpening, created, lock(userId, id));
        }
        if (oldOpening.compareTo(newOpening) != 0) {
            // Số dư đầu kỳ không nằm ở bảng ví; không tăng version thì form cũ ở nơi khác sẽ ghi đè nó mà không ai hay
            entities.lock(wallet, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
        }
        entities.refresh(wallet);
        return respond(userId, wallet);
    }

    /** Xoá vĩnh viễn ví chưa dùng, kèm số dư đầu kỳ và các giao dịch đã xoá mềm của ví (PRD A8, A26). */
    @Transactional
    public void delete(Long userId, Long id) {
        lock(userId, id);
        Wallet wallet = find(userId, id);
        if (transactions.hasTransactions(userId, id)) {
            throw new ApiException(ErrorCode.WALLET_HAS_TRANSACTIONS, "Bạn có thể lưu trữ ví để ẩn khỏi danh sách mà vẫn giữ lịch sử.");
        }
        if (linkedGoal(userId, id) != null) {
            throw new ApiException(ErrorCode.WALLET_LINKED_TO_GOAL, "Xoá mục tiêu trước, hoặc lưu trữ ví để ẩn khỏi danh sách.");
        }
        if (recurring.isUsed(userId, id)) {
            throw new ApiException(ErrorCode.WALLET_IN_USE_BY_RECURRING, "Xoá hoặc đổi ví của quy tắc trước, hoặc lưu trữ ví để ẩn khỏi danh sách.");
        }
        users.clearDefaultWallet(userId, id);
        transactions.purge(userId, id);
        wallets.delete(wallet);
    }

    @Transactional
    public WalletResponse archive(Long userId, Long id) {
        lock(userId, id);
        Wallet wallet = find(userId, id);
        if (wallet.getStatus() == WalletStatus.ACTIVE) {
            wallet.archive(clock.instant());
            users.clearDefaultWallet(userId, id);
        }
        return respondSaved(userId, wallet);
    }

    @Transactional
    public WalletResponse unarchive(Long userId, Long id) {
        lock(userId, id);
        Wallet wallet = find(userId, id);
        wallet.unarchive();
        return respondSaved(userId, wallet);
    }

    /** Ví phải của người dùng và đang hoạt động; giữ nguyên như vậy tới hết transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void requireActive(Long userId, Long id) {
        LockedWallet wallet = lock(userId, id).get(id);
        if (wallet == null) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
        if (wallet.isArchived()) {
            throw new ApiException(ErrorCode.WALLET_ARCHIVED);
        }
    }

    private Map<Long, LockedWallet> lock(Long userId, Long id) {
        return ledger.lockWallets(userId, List.of(id));
    }

    private Wallet find(Long userId, Long id) {
        return wallets.findByIdAndUserId(id, userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    private BigDecimal openingBalance(Long userId, Long id) {
        return transactions.openingBalances(userId, List.of(id)).getOrDefault(id, BigDecimal.ZERO);
    }

    /** Id mục tiêu đang gắn với ví, hoặc null. */
    private Long linkedGoal(Long userId, Long id) {
        return goals.findLinked(userId, List.of(id)).get(id);
    }

    private WalletResponse respondSaved(Long userId, Wallet wallet) {
        wallets.saveAndFlush(wallet);
        return respond(userId, wallet);
    }

    private WalletResponse respond(Long userId, Wallet wallet) {
        return WalletResponse.of(wallet, openingBalance(userId, wallet.getId()), linkedGoal(userId, wallet.getId()));
    }

    private static void requireSavingsNotNegative(WalletType type, BigDecimal balance) {
        if (type == WalletType.SAVINGS && balance.signum() < 0) {
            throw new ApiException(ErrorCode.SAVINGS_BALANCE_NEGATIVE);
        }
    }
}
