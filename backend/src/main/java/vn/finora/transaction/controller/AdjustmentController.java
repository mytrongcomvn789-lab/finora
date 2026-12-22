package vn.finora.transaction.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.transaction.dto.CreateAdjustmentRequest;
import vn.finora.transaction.dto.TransactionResponse;
import vn.finora.transaction.service.TransactionCreator;

/** Đường dẫn thuộc về ví nhưng kết quả là một giao dịch, nên nằm ở module giao dịch. */
@RestController
public class AdjustmentController {

    private final TransactionCreator creator;

    AdjustmentController(TransactionCreator creator) {
        this.creator = creator;
    }

    @PostMapping("/api/v1/wallets/{walletId}/adjustments")
    ResponseEntity<TransactionResponse> create(@AuthenticatedUserId Long userId, @PathVariable Long walletId,
            @Valid @RequestBody CreateAdjustmentRequest body) {
        return TransactionController.respond(creator.adjust(userId, walletId, body));
    }
}
