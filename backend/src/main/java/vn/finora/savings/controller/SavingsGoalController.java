package vn.finora.savings.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.Set;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.common.web.PageResponse;
import vn.finora.savings.dto.ContributionResponse;
import vn.finora.savings.dto.ContributionResult;
import vn.finora.savings.dto.CreateContributionRequest;
import vn.finora.savings.dto.CreateSavingsGoalRequest;
import vn.finora.savings.dto.CreateWithdrawalRequest;
import vn.finora.savings.dto.SavingsGoalResponse;
import vn.finora.savings.dto.UpdateSavingsGoalRequest;
import vn.finora.savings.entity.GoalStatus;
import vn.finora.savings.service.ContributionService;
import vn.finora.savings.service.SavingsGoalService;

@RestController
@RequestMapping("/api/v1/savings-goals")
public class SavingsGoalController {

    private final SavingsGoalService goals;
    private final ContributionService contributions;

    SavingsGoalController(SavingsGoalService goals, ContributionService contributions) {
        this.goals = goals;
        this.contributions = contributions;
    }

    @GetMapping
    List<SavingsGoalResponse> list(@AuthenticatedUserId Long userId, @RequestParam(defaultValue = "") Set<GoalStatus> status) {
        return goals.list(userId, status);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SavingsGoalResponse create(@AuthenticatedUserId Long userId, @Valid @RequestBody CreateSavingsGoalRequest body) {
        return goals.create(userId, body);
    }

    @GetMapping("/{id}")
    SavingsGoalResponse get(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return goals.get(userId, id);
    }

    @PutMapping("/{id}")
    SavingsGoalResponse update(@AuthenticatedUserId Long userId, @PathVariable Long id, @Valid @RequestBody UpdateSavingsGoalRequest body) {
        return goals.update(userId, id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        goals.delete(userId, id);
    }

    @PostMapping("/{id}/complete")
    SavingsGoalResponse complete(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return goals.complete(userId, id);
    }

    @GetMapping("/{id}/contributions")
    PageResponse<ContributionResponse> listContributions(@AuthenticatedUserId Long userId, @PathVariable Long id,
            @RequestParam(defaultValue = "0") @Min(0) @Max(PageResponse.MAX_PAGE) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @ParameterObject @SortDefault(sort = "contributionDate", direction = Sort.Direction.DESC) Sort sort) {
        if (!sort.stream().allMatch(order -> order.getProperty().equals("contributionDate"))) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "sort", "Không sắp xếp được theo trường này");
        }
        // Thêm id để thứ tự giữa các trang không đổi
        return contributions.list(userId, id, PageRequest.of(page, size, sort.and(Sort.by(Sort.Direction.DESC, "id"))));
    }

    @PostMapping("/{id}/contributions")
    ResponseEntity<ContributionResult> deposit(@AuthenticatedUserId Long userId, @PathVariable Long id,
            @Valid @RequestBody CreateContributionRequest body) {
        return respond(contributions.deposit(userId, id, body));
    }

    @PostMapping("/{id}/withdrawals")
    ResponseEntity<ContributionResult> withdraw(@AuthenticatedUserId Long userId, @PathVariable Long id,
            @Valid @RequestBody CreateWithdrawalRequest body) {
        return respond(contributions.withdraw(userId, id, body));
    }

    /** 201 khi ghi mới, 200 khi trả lại kết quả cũ của yêu cầu gửi lặp. */
    private static ResponseEntity<ContributionResult> respond(ContributionService.Recorded recorded) {
        return recorded.replayed()
                ? ResponseEntity.ok().header("Idempotent-Replay", "true").body(recorded.result())
                : ResponseEntity.status(HttpStatus.CREATED).body(recorded.result());
    }
}
