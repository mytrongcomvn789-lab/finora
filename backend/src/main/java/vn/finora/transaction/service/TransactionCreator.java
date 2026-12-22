package vn.finora.transaction.service;

import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import vn.finora.common.error.ConstraintErrors;
import vn.finora.transaction.dto.CreateAdjustmentRequest;
import vn.finora.transaction.dto.TransactionInput;

/**
 * Tạo giao dịch từ một request. Cố ý không có {@code @Transactional}: khi vướng ràng buộc chống trùng,
 * transaction cũ đã hỏng nên phải đọc lại bằng transaction mới.
 */
@Component
public class TransactionCreator {

    private static final String CLIENT_REQUEST_CONSTRAINT = "uq_transactions_client_request";

    private final TransactionService transactions;

    TransactionCreator(TransactionService transactions) {
        this.transactions = transactions;
    }

    public CreatedTransaction create(Long userId, UUID clientRequestId, TransactionInput input) {
        return replayIfDuplicate(userId, clientRequestId, () -> transactions.create(userId, clientRequestId, input));
    }

    public CreatedTransaction adjust(Long userId, Long walletId, CreateAdjustmentRequest request) {
        return replayIfDuplicate(userId, request.clientRequestId(), () -> transactions.adjust(userId, walletId, request));
    }

    private CreatedTransaction replayIfDuplicate(Long userId, UUID clientRequestId, Supplier<CreatedTransaction> creation) {
        try {
            return creation.get();
        } catch (DataIntegrityViolationException e) {
            if (!CLIENT_REQUEST_CONSTRAINT.equals(ConstraintErrors.constraintName(e).orElse(null))) {
                throw e;
            }
            return transactions.findReplay(userId, clientRequestId).orElseThrow(() -> e);
        }
    }
}
