package vn.finora.savings.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.validation.Dates;
import vn.finora.ledger.repository.LockedWallet;
import vn.finora.ledger.service.LedgerService;
import vn.finora.savings.dto.CreateSavingsGoalRequest;
import vn.finora.savings.dto.GoalDetails;
import vn.finora.savings.dto.SavingsGoalResponse;
import vn.finora.savings.dto.UpdateSavingsGoalRequest;
import vn.finora.savings.entity.GoalStatus;
import vn.finora.savings.entity.SavingsGoal;
import vn.finora.savings.repository.SavingsGoalRepository;
import vn.finora.wallet.dto.CreateWalletRequest;
import vn.finora.wallet.entity.Wallet;
import vn.finora.wallet.entity.WalletType;
import vn.finora.wallet.service.WalletService;

/**
 * Mọi thao tác ghi đều khoá ví tiết kiệm trước rồi mới đọc mục tiêu. Hook giao dịch cũng chạy khi ví đã khoá,
 * nên trạng thái mục tiêu không bao giờ được quyết định theo số dư cũ.
 */
@Service
public class SavingsGoalService {

    private final SavingsGoalRepository goals;
    private final WalletService wallets;
    private final LedgerService ledger;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    SavingsGoalService(SavingsGoalRepository goals, WalletService wallets, LedgerService ledger,
            ApplicationEventPublisher events, Clock clock) {
        this.goals = goals;
        this.wallets = wallets;
        this.ledger = ledger;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<SavingsGoalResponse> list(Long userId, Set<GoalStatus> statuses) {
        List<SavingsGoal> found = goals.findByUserIdOrderByCreatedAtAscIdAsc(userId).stream()
                .filter(goal -> statuses.isEmpty() || statuses.contains(goal.getStatus()))
                .toList();
        Map<Long, Wallet> walletById = wallets.findAll(userId, found.stream().map(SavingsGoal::getWalletId).toList());
        return found.stream().map(goal -> SavingsGoalResponse.of(goal, walletById.get(goal.getWalletId()))).toList();
    }

    @Transactional(readOnly = true)
    public SavingsGoalResponse get(Long userId, Long id) {
        return respond(userId, find(userId, id));
    }

    @Transactional
    public SavingsGoalResponse create(Long userId, CreateSavingsGoalRequest request) {
        requireUsableDates(request);
        Long walletId = request.walletId() != null ? request.walletId() : createWallet(userId, request);
        BigDecimal balance = lockUnlinkedSavingsWallet(userId, walletId);
        SavingsGoal goal = new SavingsGoal(userId, walletId);
        apply(goal, request);
        if (goal.isReachedBy(balance)) {
            goal.complete(clock.instant());
        }
        return save(userId, goal);
    }

    @Transactional
    public SavingsGoalResponse update(Long userId, Long id, UpdateSavingsGoalRequest request) {
        requireUsableDates(request);
        if (request.status() == GoalStatus.COMPLETED) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "status", "Chỉ mở lại hoặc huỷ được mục tiêu ở đây");
        }
        BigDecimal balance = lockWalletOf(userId, id);
        SavingsGoal goal = find(userId, id);
        if (goal.getVersion() != request.version()) {
            throw ApiException.changedElsewhere();
        }
        boolean targetChanged = goal.getTargetAmount().compareTo(request.targetAmount()) != 0;
        apply(goal, request);
        if (request.status() == GoalStatus.CANCELLED) {
            goal.cancel();
        } else if (request.status() == GoalStatus.IN_PROGRESS) {
            goal.reopen();
        }
        if (targetChanged && goal.getStatus() == GoalStatus.IN_PROGRESS && goal.isReachedBy(balance)) {
            goal.complete(clock.instant());
            events.publishEvent(GoalCompletedEvent.of(userId, goal));
        } else if (targetChanged && goal.getStatus() == GoalStatus.COMPLETED && !goal.isReachedBy(balance)) {
            goal.reopen();
        }
        return save(userId, goal);
    }

    /** Đánh dấu hoàn thành thủ công, kể cả khi chưa đủ tiền. */
    @Transactional
    public SavingsGoalResponse complete(Long userId, Long id) {
        lockWalletOf(userId, id);
        SavingsGoal goal = find(userId, id);
        if (goal.getStatus() == GoalStatus.CANCELLED) {
            throw new ApiException(ErrorCode.GOAL_CANCELLED, "Mở lại mục tiêu trước khi đánh dấu hoàn thành.");
        }
        if (goal.getStatus() == GoalStatus.IN_PROGRESS) {
            goal.complete(clock.instant());
        }
        return save(userId, goal);
    }

    /** Xoá mục tiêu và lịch sử góp, rút; ví tiết kiệm và các giao dịch chuyển tiền giữ nguyên. */
    @Transactional
    public void delete(Long userId, Long id) {
        lockWalletOf(userId, id);
        goals.delete(find(userId, id));
    }

    private Long createWallet(Long userId, CreateSavingsGoalRequest request) {
        String name = request.newWalletName() != null ? request.newWalletName() : request.name();
        return wallets.create(userId, new CreateWalletRequest(name, WalletType.SAVINGS, null, BigDecimal.ZERO)).id();
    }

    /** @return số dư hiện tại của ví */
    private BigDecimal lockUnlinkedSavingsWallet(Long userId, Long walletId) {
        LockedWallet wallet = ledger.lockWallets(userId, List.of(walletId)).get(walletId);
        if (wallet == null) {
            throw ApiException.onField(ErrorCode.NOT_FOUND, "walletId", "Không tìm thấy ví");
        }
        if (!wallet.isSavings()) {
            throw walletError(ErrorCode.WALLET_NOT_SAVINGS);
        }
        if (wallet.isArchived()) {
            throw walletError(ErrorCode.WALLET_ARCHIVED);
        }
        if (!goals.findByUserIdAndWalletIdIn(userId, List.of(walletId)).isEmpty()) {
            throw walletError(ErrorCode.SAVINGS_WALLET_ALREADY_LINKED);
        }
        return wallet.getCurrentBalance();
    }

    private static ApiException walletError(ErrorCode code) {
        return ApiException.onField(code, "walletId", code.title());
    }

    /** @return số dư hiện tại của ví gắn với mục tiêu */
    private BigDecimal lockWalletOf(Long userId, Long goalId) {
        Long walletId = goals.findWalletId(goalId, userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        return ledger.lockWallets(userId, List.of(walletId)).get(walletId).getCurrentBalance();
    }

    private static void requireUsableDates(GoalDetails details) {
        Dates.requireUsable("startDate", details.startDate());
        if (details.targetDate() == null) {
            return;
        }
        Dates.requireUsable("targetDate", details.targetDate());
        if (details.targetDate().isBefore(details.startDate())) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "targetDate", "Ngày mục tiêu phải từ ngày bắt đầu trở đi");
        }
    }

    private static void apply(SavingsGoal goal, GoalDetails details) {
        goal.setDetails(details.name(), details.description(), details.targetAmount(), details.startDate(), details.targetDate());
    }

    private SavingsGoal find(Long userId, Long id) {
        return goals.findByIdAndUserId(id, userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    private SavingsGoalResponse save(Long userId, SavingsGoal goal) {
        return respond(userId, goals.saveAndFlush(goal));
    }

    private SavingsGoalResponse respond(Long userId, SavingsGoal goal) {
        return SavingsGoalResponse.of(goal, wallets.findAll(userId, List.of(goal.getWalletId())).get(goal.getWalletId()));
    }
}
