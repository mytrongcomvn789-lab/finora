package vn.finora.recurring.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.category.entity.Category;
import vn.finora.category.service.CategoryService;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.validation.Dates;
import vn.finora.recurring.dto.CreateRecurringTransactionRequest;
import vn.finora.recurring.dto.RecurringDetails;
import vn.finora.recurring.dto.RecurringTransactionResponse;
import vn.finora.recurring.dto.UpdateRecurringTransactionRequest;
import vn.finora.recurring.entity.RecurringExecution;
import vn.finora.recurring.entity.RecurringStatus;
import vn.finora.recurring.entity.RecurringTransaction;
import vn.finora.recurring.repository.RecurringExecutionRepository;
import vn.finora.recurring.repository.RecurringExecutionRepository.PendingCount;
import vn.finora.recurring.repository.RecurringTransactionRepository;
import vn.finora.transaction.dto.TransactionInput;
import vn.finora.transaction.entity.TransactionType;
import vn.finora.transaction.service.TransactionService;
import vn.finora.wallet.entity.Wallet;
import vn.finora.wallet.service.WalletService;

/** Quản lý quy tắc định kỳ. Mọi thao tác ghi đều khoá quy tắc trước, cùng thứ tự với bộ lập lịch (docs/ARCHITECTURE.md §6.3). */
@Service
public class RecurringService {

    private final RecurringTransactionRepository rules;
    private final RecurringExecutionRepository executions;
    private final TransactionService transactions;
    private final WalletService wallets;
    private final CategoryService categories;
    private final Clock clock;

    RecurringService(RecurringTransactionRepository rules, RecurringExecutionRepository executions, TransactionService transactions,
            WalletService wallets, CategoryService categories, Clock clock) {
        this.rules = rules;
        this.executions = executions;
        this.transactions = transactions;
        this.wallets = wallets;
        this.categories = categories;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<RecurringTransactionResponse> list(Long userId, Set<RecurringStatus> statuses) {
        return respond(userId, rules.findAllSorted(userId).stream()
                .filter(rule -> statuses.isEmpty() || statuses.contains(rule.getStatus())).toList());
    }

    @Transactional(readOnly = true)
    public RecurringTransactionResponse get(Long userId, Long id) {
        return respond(userId, rules.findByIdAndUserId(id, userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND)));
    }

    @Transactional
    public RecurringTransactionResponse create(Long userId, CreateRecurringTransactionRequest request) {
        requireUsableDates(request);
        requireNotInPast(request.startDate());
        return save(userId, new RecurringTransaction(userId), request, request.startDate());
    }

    /** Không ảnh hưởng giao dịch đã tạo và kỳ đang chờ xác nhận. */
    @Transactional
    public RecurringTransactionResponse update(Long userId, Long id, UpdateRecurringTransactionRequest request) {
        requireUsableDates(request);
        RecurringTransaction rule = lock(userId, id);
        if (rule.getVersion() != request.version()) {
            throw ApiException.changedElsewhere();
        }
        if (!request.startDate().equals(rule.getStartDate())) {
            requireNotInPast(request.startDate());
        }
        return save(userId, rule, request, earliestNext(rule));
    }

    /** Xoá quy tắc và lịch sử thực hiện; giao dịch đã tạo giữ nguyên. */
    @Transactional
    public void delete(Long userId, Long id) {
        rules.delete(lock(userId, id));
    }

    @Transactional
    public RecurringTransactionResponse pause(Long userId, Long id) {
        RecurringTransaction rule = lock(userId, id, RecurringStatus.ACTIVE);
        rule.pause();
        return respondSaved(userId, rule);
    }

    @Transactional
    public RecurringTransactionResponse resume(Long userId, Long id) {
        RecurringTransaction rule = lock(userId, id, RecurringStatus.PAUSED);
        rule.resume(earliestNext(rule));
        return respondSaved(userId, rule);
    }

    @Transactional
    public RecurringTransactionResponse skipNext(Long userId, Long id) {
        RecurringTransaction rule = lock(userId, id, RecurringStatus.ACTIVE);
        RecurringExecution execution = new RecurringExecution(rule);
        execution.skip(clock.instant());
        executions.save(execution);
        rule.advance();
        return respondSaved(userId, rule);
    }

    private RecurringTransactionResponse save(Long userId, RecurringTransaction rule, RecurringDetails details, LocalDate earliest) {
        // Kiểm tra như một giao dịch hôm nay, để kỳ sau không thất bại vì dữ liệu sai từ đầu
        transactions.requireUsable(userId, new TransactionInput(TransactionType.valueOf(details.type().name()), details.walletId(),
                details.toWalletId(), details.categoryId(), details.amount(), details.name(), details.note(), LocalDate.now(clock)));
        rule.setDetails(details.name(), details.type(), details.amount(), details.walletId(), details.toWalletId(), details.categoryId(),
                details.note(), details.mode());
        rule.setSchedule(details.frequency(), details.startDate(), details.endDate(), earliest);
        return respondSaved(userId, rule);
    }

    /** Từ hôm nay trở đi và sau mọi kỳ đã có kết quả, kể cả kỳ sắp tới đã bỏ qua. */
    private LocalDate earliestNext(RecurringTransaction rule) {
        LocalDate today = LocalDate.now(clock);
        return executions.findLastScheduledDate(rule.getUserId(), rule.getId())
                .map(last -> last.plusDays(1)).filter(date -> date.isAfter(today)).orElse(today);
    }

    private static void requireUsableDates(RecurringDetails details) {
        Dates.requireUsable("startDate", details.startDate());
        if (details.endDate() == null) {
            return;
        }
        Dates.requireUsable("endDate", details.endDate());
        if (details.endDate().isBefore(details.startDate())) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "endDate", "Ngày kết thúc phải từ ngày bắt đầu trở đi");
        }
    }

    private void requireNotInPast(LocalDate startDate) {
        if (startDate.isBefore(LocalDate.now(clock))) {
            throw ApiException.onField(ErrorCode.RECURRING_START_IN_PAST, "startDate", ErrorCode.RECURRING_START_IN_PAST.title());
        }
    }

    private RecurringTransaction lock(Long userId, Long id) {
        return rules.lockForChange(id, userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    private RecurringTransaction lock(Long userId, Long id, RecurringStatus required) {
        RecurringTransaction rule = lock(userId, id);
        if (rule.getStatus() != required) {
            throw new ApiException(ErrorCode.RECURRING_NOT_ACTIVE);
        }
        return rule;
    }

    private RecurringTransactionResponse respondSaved(Long userId, RecurringTransaction rule) {
        return respond(userId, rules.saveAndFlush(rule));
    }

    private RecurringTransactionResponse respond(Long userId, RecurringTransaction rule) {
        return respond(userId, List.of(rule)).getFirst();
    }

    private List<RecurringTransactionResponse> respond(Long userId, List<RecurringTransaction> found) {
        Map<Long, Wallet> walletById = wallets.findAll(userId, found.stream()
                .flatMap(rule -> Stream.of(rule.getWalletId(), rule.getToWalletId())).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, Category> categoryById = categories.findAll(userId,
                found.stream().map(RecurringTransaction::getCategoryId).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, Integer> pending = executions
                .countPending(userId, found.stream().map(RecurringTransaction::getId).toList(), LocalDate.now(clock)).stream()
                .collect(Collectors.toMap(PendingCount::getRuleId, PendingCount::getTotal));
        return found.stream().map(rule -> RecurringTransactionResponse.of(rule, walletById.get(rule.getWalletId()),
                rule.getToWalletId() == null ? null : walletById.get(rule.getToWalletId()),
                rule.getCategoryId() == null ? null : categoryById.get(rule.getCategoryId()),
                pending.getOrDefault(rule.getId(), 0))).toList();
    }
}
