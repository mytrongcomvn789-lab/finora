package vn.finora.recurring.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.common.web.PageResponse;
import vn.finora.recurring.dto.ConfirmExecutionRequest;
import vn.finora.recurring.dto.ConfirmedExecutionResponse;
import vn.finora.recurring.dto.CreateRecurringTransactionRequest;
import vn.finora.recurring.dto.RecurringExecutionResponse;
import vn.finora.recurring.dto.RecurringTransactionResponse;
import vn.finora.recurring.dto.UpdateRecurringTransactionRequest;
import vn.finora.recurring.entity.RecurringStatus;
import vn.finora.recurring.service.RecurringExecutionService;
import vn.finora.recurring.service.RecurringService;

@RestController
@RequestMapping("/api/v1/recurring-transactions")
public class RecurringTransactionController {

    private final RecurringService rules;
    private final RecurringExecutionService executions;

    RecurringTransactionController(RecurringService rules, RecurringExecutionService executions) {
        this.rules = rules;
        this.executions = executions;
    }

    @GetMapping
    List<RecurringTransactionResponse> list(@AuthenticatedUserId Long userId, @RequestParam(defaultValue = "") Set<RecurringStatus> status) {
        return rules.list(userId, status);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    RecurringTransactionResponse create(@AuthenticatedUserId Long userId, @Valid @RequestBody CreateRecurringTransactionRequest body) {
        return rules.create(userId, body);
    }

    @GetMapping("/{id}")
    RecurringTransactionResponse get(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return rules.get(userId, id);
    }

    @PutMapping("/{id}")
    RecurringTransactionResponse update(@AuthenticatedUserId Long userId, @PathVariable Long id,
            @Valid @RequestBody UpdateRecurringTransactionRequest body) {
        return rules.update(userId, id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        rules.delete(userId, id);
    }

    @PostMapping("/{id}/pause")
    RecurringTransactionResponse pause(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return rules.pause(userId, id);
    }

    @PostMapping("/{id}/resume")
    RecurringTransactionResponse resume(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return rules.resume(userId, id);
    }

    @PostMapping("/{id}/skip-next")
    RecurringTransactionResponse skipNext(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return rules.skipNext(userId, id);
    }

    @GetMapping("/{id}/executions")
    PageResponse<RecurringExecutionResponse> listExecutions(@AuthenticatedUserId Long userId, @PathVariable Long id,
            @RequestParam(defaultValue = "0") @Min(0) @Max(PageResponse.MAX_PAGE) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return executions.list(userId, id, page, size);
    }

    @PostMapping("/{id}/executions/{executionId}/confirm")
    ConfirmedExecutionResponse confirm(@AuthenticatedUserId Long userId, @PathVariable Long id, @PathVariable Long executionId,
            @Valid @RequestBody ConfirmExecutionRequest body) {
        return executions.confirm(userId, id, executionId, body.amount());
    }

    @PostMapping("/{id}/executions/{executionId}/skip")
    RecurringExecutionResponse skip(@AuthenticatedUserId Long userId, @PathVariable Long id, @PathVariable Long executionId) {
        return executions.skip(userId, id, executionId);
    }
}
