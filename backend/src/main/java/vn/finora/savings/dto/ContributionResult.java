package vn.finora.savings.dto;

import vn.finora.transaction.dto.TransactionResponse;

/** @param contribution null chỉ khi gửi lặp mà giao dịch cũ không còn (hoặc chưa từng) là lần góp, rút của mục tiêu này */
public record ContributionResult(ContributionResponse contribution, TransactionResponse transaction, SavingsGoalResponse goal) {
}
