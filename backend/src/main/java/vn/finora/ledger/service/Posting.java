package vn.finora.ledger.service;

import java.math.BigDecimal;

/** Thay đổi có dấu trên một ví, chưa ghi vào sổ cái. */
public record Posting(Long walletId, BigDecimal amount) {
}
