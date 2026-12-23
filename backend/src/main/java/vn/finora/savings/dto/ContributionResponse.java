package vn.finora.savings.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import vn.finora.common.time.AppClock;
import vn.finora.savings.entity.ContributionDirection;
import vn.finora.savings.entity.GoalContribution;
import vn.finora.transaction.dto.TransactionResponse;

/** @param counterpartWallet ví ở đầu kia: ví nguồn khi góp, ví đích khi rút */
public record ContributionResponse(Long id, ContributionDirection direction, BigDecimal amount, LocalDate contributionDate,
        Long transactionId, WalletRef counterpartWallet, String note, OffsetDateTime createdAt) {

    public record WalletRef(Long id, String name) {
    }

    public static ContributionResponse of(GoalContribution contribution, TransactionResponse transaction) {
        TransactionResponse.WalletRef other = contribution.getDirection() == ContributionDirection.DEPOSIT
                ? transaction.wallet() : transaction.toWallet();
        return new ContributionResponse(contribution.getId(), contribution.getDirection(), contribution.getAmount(),
                contribution.getContributionDate(), contribution.getTransactionId(), new WalletRef(other.id(), other.name()),
                transaction.note(), AppClock.toLocal(contribution.getCreatedAt()));
    }
}
