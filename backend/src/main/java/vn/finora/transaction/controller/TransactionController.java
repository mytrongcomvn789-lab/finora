package vn.finora.transaction.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.transaction.dto.CreateTransactionRequest;
import vn.finora.transaction.dto.DeletedTransactionResponse;
import vn.finora.transaction.dto.TransactionResponse;
import vn.finora.transaction.dto.UpdateTransactionRequest;
import vn.finora.transaction.service.CreatedTransaction;
import vn.finora.transaction.service.TransactionCreator;
import vn.finora.transaction.service.TransactionService;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final TransactionService transactions;
    private final TransactionCreator creator;

    TransactionController(TransactionService transactions, TransactionCreator creator) {
        this.transactions = transactions;
        this.creator = creator;
    }

    @PostMapping
    ResponseEntity<TransactionResponse> create(@AuthenticatedUserId Long userId, @Valid @RequestBody CreateTransactionRequest body) {
        CreatedTransaction result = creator.create(userId, body.clientRequestId(), body.toInput());
        return result.replayed()
                ? ResponseEntity.ok().header("Idempotent-Replay", "true").body(result.transaction())
                : ResponseEntity.status(HttpStatus.CREATED).body(result.transaction());
    }

    @GetMapping("/{id}")
    TransactionResponse get(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return transactions.get(userId, id);
    }

    @PutMapping("/{id}")
    TransactionResponse update(@AuthenticatedUserId Long userId, @PathVariable Long id, @Valid @RequestBody UpdateTransactionRequest body) {
        return transactions.update(userId, id, body.version(), body.toInput());
    }

    @DeleteMapping("/{id}")
    DeletedTransactionResponse delete(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return transactions.delete(userId, id);
    }

    @PostMapping("/{id}/restore")
    TransactionResponse restore(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return transactions.restore(userId, id);
    }
}
