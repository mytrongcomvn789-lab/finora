package vn.finora.savings.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.ledger.repository.LockedWallet;
import vn.finora.ledger.service.LedgerService;
import vn.finora.savings.entity.ContributionDirection;
import vn.finora.savings.entity.GoalContribution;
import vn.finora.savings.entity.GoalStatus;
import vn.finora.savings.entity.SavingsGoal;
import vn.finora.savings.repository.GoalContributionRepository;
import vn.finora.savings.repository.SavingsGoalRepository;
import vn.finora.transaction.entity.TransactionType;
import vn.finora.transaction.service.TransactionLifecycleHook;
import vn.finora.transaction.service.TransactionSnapshot;

/** Giữ lịch sử góp, rút và trạng thái mục tiêu khớp với giao dịch, dù giao dịch đến từ màn hình nào (docs/ARCHITECTURE.md §6.5). */
@Component
@Transactional(propagation = Propagation.MANDATORY)
class GoalContributionHook implements TransactionLifecycleHook {

    private final SavingsGoalRepository goals;
    private final GoalContributionRepository contributions;
    private final LedgerService ledger;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    GoalContributionHook(SavingsGoalRepository goals, GoalContributionRepository contributions, LedgerService ledger,
            ApplicationEventPublisher events, Clock clock) {
        this.goals = goals;
        this.contributions = contributions;
        this.ledger = ledger;
        this.events = events;
        this.clock = clock;
    }

    @Override
    public void afterChange(Long userId, Long transactionId, TransactionSnapshot before, TransactionSnapshot after) {
        Set<Long> walletIds = Stream.of(before, after).filter(Objects::nonNull)
                .flatMap(snapshot -> snapshot.walletIds().stream()).collect(Collectors.toSet());
        // Bản ghi góp, rút chỉ có ở ví đang gắn mục tiêu: ví của mục tiêu không đổi được, xoá mục tiêu thì xoá luôn bản ghi
        List<SavingsGoal> affected = goals.findByUserIdAndWalletIdIn(userId, walletIds);
        if (affected.isEmpty()) {
            return;
        }
        syncContributions(userId, transactionId, after, affected);
        completeReached(userId, before, after, affected);
    }

    private void syncContributions(Long userId, Long transactionId, TransactionSnapshot after, List<SavingsGoal> affected) {
        List<GoalContribution> existing = contributions.findByUserIdAndTransactionId(userId, transactionId);
        if (after == null) {
            Instant now = clock.instant();
            existing.forEach(contribution -> contribution.delete(now));
            return;
        }
        Map<Long, ContributionDirection> wanted = directions(after, affected);
        for (GoalContribution contribution : existing) {
            ContributionDirection direction = wanted.remove(contribution.getGoalId());
            if (direction == null) {
                contributions.delete(contribution);
            } else {
                contribution.follow(direction, after.amount(), after.transactionDate());
            }
        }
        wanted.forEach((goalId, direction) -> {
            GoalContribution contribution = new GoalContribution(userId, goalId, transactionId);
            contribution.follow(direction, after.amount(), after.transactionDate());
            contributions.save(contribution);
        });
    }

    /** Hướng góp, rút theo id mục tiêu; chuyển giữa hai ví tiết kiệm là rút ở mục tiêu này và góp ở mục tiêu kia. */
    private static Map<Long, ContributionDirection> directions(TransactionSnapshot transaction, List<SavingsGoal> affected) {
        Map<Long, ContributionDirection> directions = new HashMap<>();
        if (transaction.type() == TransactionType.TRANSFER) {
            for (SavingsGoal goal : affected) {
                if (goal.getWalletId().equals(transaction.toWalletId())) {
                    directions.put(goal.getId(), ContributionDirection.DEPOSIT);
                } else if (goal.getWalletId().equals(transaction.walletId())) {
                    directions.put(goal.getId(), ContributionDirection.WITHDRAWAL);
                }
            }
        }
        return directions;
    }

    /**
     * Chỉ hoàn thành khi số dư vừa vượt qua mức mục tiêu. Mục tiêu người dùng mở lại lúc đã đủ tiền thì giữ nguyên,
     * và mục tiêu đã hoàn thành không tự mở lại khi số dư giảm (PRD A30).
     */
    private void completeReached(Long userId, TransactionSnapshot before, TransactionSnapshot after, List<SavingsGoal> affected) {
        List<SavingsGoal> open = affected.stream().filter(goal -> goal.getStatus() == GoalStatus.IN_PROGRESS).toList();
        if (open.isEmpty()) {
            return;
        }
        // Các ví này vốn đang được khoá trong cùng transaction; gọi lại chỉ để đọc số dư mới
        Map<Long, LockedWallet> wallets = ledger.lockWallets(userId, open.stream().map(SavingsGoal::getWalletId).toList());
        for (SavingsGoal goal : open) {
            BigDecimal balance = wallets.get(goal.getWalletId()).getCurrentBalance();
            BigDecimal previous = balance.subtract(effect(after, goal)).add(effect(before, goal));
            if (goal.isReachedBy(balance) && !goal.isReachedBy(previous)) {
                goal.complete(clock.instant());
                events.publishEvent(GoalCompletedEvent.of(userId, goal));
            }
        }
    }

    private static BigDecimal effect(TransactionSnapshot transaction, SavingsGoal goal) {
        return transaction == null ? BigDecimal.ZERO : transaction.effectOn(goal.getWalletId());
    }
}
