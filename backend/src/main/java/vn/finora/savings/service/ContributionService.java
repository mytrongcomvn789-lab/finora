package vn.finora.savings.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.error.FieldProblem;
import vn.finora.common.web.PageResponse;
import vn.finora.savings.dto.ContributionResponse;
import vn.finora.savings.dto.ContributionResult;
import vn.finora.savings.dto.CreateContributionRequest;
import vn.finora.savings.dto.CreateWithdrawalRequest;
import vn.finora.savings.dto.SavingsGoalResponse;
import vn.finora.savings.entity.ContributionDirection;
import vn.finora.savings.entity.GoalContribution;
import vn.finora.savings.entity.GoalStatus;
import vn.finora.savings.repository.GoalContributionRepository;
import vn.finora.transaction.dto.TransactionInput;
import vn.finora.transaction.dto.TransactionResponse;
import vn.finora.transaction.entity.TransactionType;
import vn.finora.transaction.service.CreatedTransaction;
import vn.finora.transaction.service.TransactionCreator;
import vn.finora.transaction.service.TransactionService;
import vn.finora.wallet.entity.WalletStatus;

/**
 * Góp và rút chỉ là tạo giao dịch TRANSFER; bản ghi góp, rút do {@link GoalContributionHook} ghi trong cùng transaction đó.
 * Cố ý không có {@code @Transactional}, vì {@link TransactionCreator} cần tự mở transaction khi gặp yêu cầu gửi lặp.
 */
@Service
public class ContributionService {

    private static final int TITLE_MAX = 100;

    private final SavingsGoalService goals;
    private final GoalContributionRepository contributions;
    private final TransactionCreator creator;
    private final TransactionService transactions;

    ContributionService(SavingsGoalService goals, GoalContributionRepository contributions, TransactionCreator creator,
            TransactionService transactions) {
        this.goals = goals;
        this.contributions = contributions;
        this.creator = creator;
        this.transactions = transactions;
    }

    /** {@code replayed}: yêu cầu gửi lặp, trả lại lần góp, rút đã ghi trước đó. */
    public record Recorded(ContributionResult result, boolean replayed) {
    }

    public PageResponse<ContributionResponse> list(Long userId, Long goalId, Pageable pageable) {
        goals.get(userId, goalId);
        Page<GoalContribution> page = contributions.findByUserIdAndGoalIdAndDeletedAtIsNull(userId, goalId, pageable);
        Map<Long, TransactionResponse> byId = transactions.findAll(userId,
                page.getContent().stream().map(GoalContribution::getTransactionId).toList());
        // Giao dịch có thể vừa bị xoá giữa hai truy vấn
        List<ContributionResponse> items = page.getContent().stream().filter(c -> byId.containsKey(c.getTransactionId()))
                .map(c -> ContributionResponse.of(c, byId.get(c.getTransactionId()))).toList();
        return new PageResponse<>(items, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    public Recorded deposit(Long userId, Long goalId, CreateContributionRequest request) {
        return record(userId, goalId, request.clientRequestId(), ContributionDirection.DEPOSIT, "sourceWalletId",
                request.sourceWalletId(), request.amount(), request.contributionDate(), request.note());
    }

    public Recorded withdraw(Long userId, Long goalId, CreateWithdrawalRequest request) {
        return record(userId, goalId, request.clientRequestId(), ContributionDirection.WITHDRAWAL, "destinationWalletId",
                request.destinationWalletId(), request.amount(), request.contributionDate(), request.note());
    }

    private Recorded record(Long userId, Long goalId, UUID clientRequestId, ContributionDirection direction, String otherWalletField,
            Long otherWalletId, BigDecimal amount, LocalDate date, String note) {
        SavingsGoalResponse goal = goals.get(userId, goalId);
        // Trước mọi kiểm tra khác: gửi lặp phải trả kết quả cũ dù mục tiêu vừa bị huỷ
        Optional<CreatedTransaction> replay = transactions.findReplay(userId, clientRequestId);
        if (replay.isPresent()) {
            return respond(userId, goalId, replay.get());
        }
        requireOpen(goal, otherWalletField, otherWalletId);

        boolean deposit = direction == ContributionDirection.DEPOSIT;
        Long goalWalletId = goal.wallet().id();
        TransactionInput input = new TransactionInput(TransactionType.TRANSFER, deposit ? otherWalletId : goalWalletId,
                deposit ? goalWalletId : otherWalletId, null, amount,
                title(deposit ? "Góp tiết kiệm: " : "Rút tiết kiệm: ", goal.name()), note, date);
        try {
            return respond(userId, goalId, creator.create(userId, clientRequestId, input));
        } catch (ApiException e) {
            throw renameFields(e, Map.of(deposit ? "walletId" : "toWalletId", otherWalletField, "transactionDate", "contributionDate"));
        }
    }

    private static void requireOpen(SavingsGoalResponse goal, String otherWalletField, Long otherWalletId) {
        if (goal.status() == GoalStatus.CANCELLED) {
            throw new ApiException(ErrorCode.GOAL_CANCELLED, "Mở lại mục tiêu trước khi góp hoặc rút tiền.");
        }
        if (goal.wallet().status() == WalletStatus.ARCHIVED) {
            throw new ApiException(ErrorCode.WALLET_ARCHIVED, "Khôi phục ví tiết kiệm của mục tiêu trước khi góp hoặc rút tiền.");
        }
        if (goal.wallet().id().equals(otherWalletId)) {
            throw ApiException.onField(ErrorCode.CONTRIBUTION_WALLET_INVALID, otherWalletField,
                    ErrorCode.CONTRIBUTION_WALLET_INVALID.title());
        }
    }

    private Recorded respond(Long userId, Long goalId, CreatedTransaction created) {
        ContributionResponse contribution = contributions
                .findByUserIdAndGoalIdAndTransactionId(userId, goalId, created.transaction().id())
                .map(found -> ContributionResponse.of(found, created.transaction())).orElse(null);
        return new Recorded(new ContributionResult(contribution, created.transaction(), goals.get(userId, goalId)), created.replayed());
    }

    /** Cắt bớt tên mục tiêu cho vừa cột tiêu đề, không cắt đôi một ký tự (như emoji). */
    static String title(String prefix, String goalName) {
        String title = prefix + goalName;
        if (title.length() <= TITLE_MAX) {
            return title;
        }
        int end = TITLE_MAX - 1;
        return title.substring(0, Character.isHighSurrogate(title.charAt(end - 1)) ? end - 1 : end) + "…";
    }

    /** Lỗi của giao dịch nói theo tên trường của giao dịch; client chỉ biết tên trường của request góp, rút. */
    private static ApiException renameFields(ApiException error, Map<String, String> names) {
        return new ApiException(error.code(), error.getMessage(), error.errors().stream()
                .map(p -> new FieldProblem(names.getOrDefault(p.field(), p.field()), p.code(), p.message())).toList());
    }
}
