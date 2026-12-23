package vn.finora.budget.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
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
import vn.finora.budget.dto.BudgetResponse;
import vn.finora.budget.dto.CreateBudgetRequest;
import vn.finora.budget.dto.UpdateBudgetRequest;
import vn.finora.budget.service.BudgetService;
import vn.finora.common.security.AuthenticatedUserId;

@RestController
@RequestMapping("/api/v1/budgets")
public class BudgetController {

    private final BudgetService budgets;

    BudgetController(BudgetService budgets) {
        this.budgets = budgets;
    }

    @GetMapping
    List<BudgetResponse> list(@AuthenticatedUserId Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return budgets.list(userId, date);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    BudgetResponse create(@AuthenticatedUserId Long userId, @Valid @RequestBody CreateBudgetRequest body) {
        return budgets.create(userId, body);
    }

    @GetMapping("/{id}")
    BudgetResponse get(@AuthenticatedUserId Long userId, @PathVariable Long id,
            @RequestParam(defaultValue = "6") @Min(1) @Max(24) int periods) {
        return budgets.get(userId, id, periods);
    }

    @PutMapping("/{id}")
    BudgetResponse update(@AuthenticatedUserId Long userId, @PathVariable Long id, @Valid @RequestBody UpdateBudgetRequest body) {
        return budgets.update(userId, id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        budgets.delete(userId, id);
    }
}
