package vn.finora.savings.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.savings.entity.SavingsGoal;
import vn.finora.savings.repository.GoalContributionRepository;
import vn.finora.savings.repository.SavingsGoalRepository;
import vn.finora.transaction.dto.TransactionResponse.GoalLink;
import vn.finora.transaction.service.TransactionGoalLinks;
import vn.finora.wallet.service.WalletGoals;

/** Cho module ví và giao dịch biết phần liên quan tới mục tiêu. */
@Component
@Transactional(propagation = Propagation.MANDATORY)
class SavingsLinks implements WalletGoals, TransactionGoalLinks {

    private final SavingsGoalRepository goals;
    private final GoalContributionRepository contributions;

    SavingsLinks(SavingsGoalRepository goals, GoalContributionRepository contributions) {
        this.goals = goals;
        this.contributions = contributions;
    }

    @Override
    public Map<Long, Long> findLinked(Long userId, Collection<Long> walletIds) {
        return goals.findByUserIdAndWalletIdIn(userId, walletIds).stream()
                .collect(Collectors.toMap(SavingsGoal::getWalletId, SavingsGoal::getId));
    }

    @Override
    public Map<Long, List<GoalLink>> findLinks(Long userId, Collection<Long> transactionIds) {
        return contributions.findLinks(userId, transactionIds).stream()
                .collect(Collectors.groupingBy(GoalContributionRepository.Link::getTransactionId, Collectors.mapping(
                        link -> new GoalLink(link.getGoalId(), link.getGoalName(), link.getDirection().name()), Collectors.toList())));
    }
}
