package vn.finora.recurring.dto;

import vn.finora.transaction.dto.TransactionResponse;

public record ConfirmedExecutionResponse(RecurringExecutionResponse execution, TransactionResponse transaction) {
}
