package vn.finora.transaction.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.common.web.PageResponse;
import vn.finora.transaction.dto.CreateTransactionRequest;
import vn.finora.transaction.dto.DeletedTransactionResponse;
import vn.finora.transaction.dto.TransactionFilter;
import vn.finora.transaction.dto.TransactionResponse;
import vn.finora.transaction.dto.UpdateTransactionRequest;
import vn.finora.transaction.entity.TransactionType;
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
        return respond(creator.create(userId, body.clientRequestId(), body.toInput()));
    }

    /** 201 khi tạo mới, 200 khi trả lại giao dịch cũ của yêu cầu gửi lặp. */
    static ResponseEntity<TransactionResponse> respond(CreatedTransaction result) {
        return result.replayed()
                ? ResponseEntity.ok().header("Idempotent-Replay", "true").body(result.transaction())
                : ResponseEntity.status(HttpStatus.CREATED).body(result.transaction());
    }

    @GetMapping
    PageResponse<TransactionResponse> list(@AuthenticatedUserId Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "") Set<TransactionType> type,
            @RequestParam(required = false) Long walletId,
            @RequestParam(defaultValue = "") Set<Long> categoryId,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) @Size(max = 100, message = "Tối đa {max} ký tự") String q,
            @RequestParam(defaultValue = "0") @Min(0) @Max(PageResponse.MAX_PAGE) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @ParameterObject @SortDefault(sort = "transactionDate", direction = Sort.Direction.DESC) Sort sort) {
        TransactionFilter filter = new TransactionFilter(from, to, type, walletId, categoryId, minAmount, maxAmount, q);
        return transactions.list(userId, filter, page, size, TransactionFilter.checkSort(sort));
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
