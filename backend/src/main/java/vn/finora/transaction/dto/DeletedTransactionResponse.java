package vn.finora.transaction.dto;

import java.time.OffsetDateTime;

/** {@code undoAvailableUntil} chỉ để giao diện biết hiện nút hoàn tác tới lúc nào. */
public record DeletedTransactionResponse(Long id, OffsetDateTime deletedAt, OffsetDateTime undoAvailableUntil) {
}
