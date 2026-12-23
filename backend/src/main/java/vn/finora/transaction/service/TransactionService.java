package vn.finora.transaction.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.category.entity.Category;
import vn.finora.category.entity.CategoryStatus;
import vn.finora.category.service.CategoryService;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.time.AppClock;
import vn.finora.common.web.PageResponse;
import vn.finora.ledger.repository.LockedWallet;
import vn.finora.ledger.service.LedgerService;
import vn.finora.transaction.dto.CreateAdjustmentRequest;
import vn.finora.transaction.dto.DeletedTransactionResponse;
import vn.finora.transaction.dto.TransactionFilter;
import vn.finora.transaction.dto.TransactionInput;
import vn.finora.transaction.dto.TransactionResponse;
import vn.finora.transaction.entity.Transaction;
import vn.finora.transaction.entity.TransactionType;
import vn.finora.transaction.repository.TransactionRepository;

/** Mọi đường tạo, sửa, xoá, khôi phục giao dịch đều đi qua đây (docs/ARCHITECTURE.md §6.2). */
@Service
public class TransactionService {

    private static final int UNDO_SECONDS = 10;

    private final TransactionRepository transactions;
    private final LedgerService ledger;
    private final CategoryService categories;
    private final TransactionViews views;
    private final TransactionRecorder recorder;
    private final Clock clock;

    TransactionService(TransactionRepository transactions, LedgerService ledger, CategoryService categories, TransactionViews views,
            TransactionRecorder recorder, Clock clock) {
        this.transactions = transactions;
        this.ledger = ledger;
        this.categories = categories;
        this.views = views;
        this.recorder = recorder;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public TransactionResponse get(Long userId, Long id) {
        return views.one(userId, find(userId, id));
    }

    /** Giao dịch chưa xoá theo id; id không có hoặc của người khác thì không có trong kết quả. */
    @Transactional(readOnly = true)
    public Map<Long, TransactionResponse> findAll(Long userId, Collection<Long> ids) {
        return views.all(userId, transactions.findByUserIdAndIdIn(userId, ids)).stream()
                .collect(Collectors.toMap(TransactionResponse::id, Function.identity()));
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> list(Long userId, TransactionFilter filter, int page, int size, Sort sort) {
        Page<Transaction> found = transactions.findAll(filter.toSpecification(userId), PageRequest.of(page, size, sort));
        return PageResponse.from(new PageImpl<>(views.all(userId, found.getContent()), found.getPageable(), found.getTotalElements()));
    }

    /**
     * Tạo giao dịch, hoặc trả lại giao dịch cũ nếu {@code clientRequestId} đã dùng. Hai yêu cầu trùng chạy đồng thời
     * trên các ví khác nhau vẫn có thể vướng ràng buộc unique; {@link TransactionCreator} xử lý trường hợp đó.
     */
    @Transactional
    public CreatedTransaction create(Long userId, UUID clientRequestId, TransactionInput input) {
        Optional<CreatedTransaction> replay = findReplay(userId, clientRequestId);
        if (replay.isPresent()) {
            return replay.get();
        }
        if (input.type() == TransactionType.ADJUSTMENT) {
            throw typeNotAllowed("Điều chỉnh số dư được thực hiện trong phần Ví.");
        }
        TransactionRules.check(input, LocalDate.now(clock));

        Map<Long, LockedWallet> locked = ledger.lockWallets(userId, TransactionSnapshot.of(input).walletIds());
        // Yêu cầu trùng có thể vừa lưu xong trong lúc yêu cầu này chờ khoá
        replay = findReplay(userId, clientRequestId);
        if (replay.isPresent()) {
            return replay.get();
        }
        return new CreatedTransaction(insert(userId, new Transaction(userId, clientRequestId), input, locked), false);
    }

    /** Tạo giao dịch cho một kỳ của quy tắc định kỳ. Chống trùng là việc của nơi gọi, và quy tắc phải đang được khoá. */
    @Transactional(propagation = Propagation.MANDATORY)
    public TransactionResponse createFromRecurring(Long userId, Long recurringTransactionId, TransactionInput input) {
        TransactionRules.check(input, LocalDate.now(clock));
        return insert(userId, Transaction.fromRecurring(userId, recurringTransactionId), input,
                ledger.lockWallets(userId, TransactionSnapshot.of(input).walletIds()));
    }

    /** Báo lỗi nếu lúc này không tạo được giao dịch như vậy; ví và danh mục giữ nguyên trạng thái tới hết transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void requireUsable(Long userId, TransactionInput input) {
        TransactionRules.check(input, LocalDate.now(clock));
        requireUsableWallets(input, ledger.lockWallets(userId, TransactionSnapshot.of(input).walletIds()), Set.of());
        requireUsableCategory(userId, input, null);
    }

    private TransactionResponse insert(Long userId, Transaction transaction, TransactionInput input, Map<Long, LockedWallet> locked) {
        requireUsableWallets(input, locked, Set.of());
        requireUsableCategory(userId, input, null);
        apply(transaction, input);
        transactions.saveAndFlush(transaction);
        recorder.record(userId, transaction, null, TransactionSnapshot.of(input), locked);
        return views.one(userId, transaction);
    }

    /** Điều chỉnh số dư ví cho bằng số dư thực tế; chênh lệch được tính khi ví đã khoá. */
    @Transactional
    public CreatedTransaction adjust(Long userId, Long walletId, CreateAdjustmentRequest request) {
        LocalDate today = LocalDate.now(clock);
        Map<Long, LockedWallet> locked = ledger.lockWallets(userId, List.of(walletId));
        // Sau khi khoá: yêu cầu trùng vừa lưu xong sẽ làm chênh lệch bằng 0
        Optional<CreatedTransaction> replay = findReplay(userId, request.clientRequestId());
        if (replay.isPresent()) {
            return replay.get();
        }
        LockedWallet wallet = locked.get(walletId);
        if (wallet == null) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
        if (wallet.isArchived()) {
            throw new ApiException(ErrorCode.WALLET_ARCHIVED, "Khôi phục ví trước khi điều chỉnh số dư.");
        }
        if (wallet.isSavings() && request.actualBalance().signum() < 0) {
            throw ApiException.onField(ErrorCode.SAVINGS_BALANCE_NEGATIVE, "actualBalance", ErrorCode.SAVINGS_BALANCE_NEGATIVE.title());
        }
        BigDecimal difference = request.actualBalance().subtract(wallet.getCurrentBalance());
        if (difference.signum() == 0) {
            throw ApiException.onField(ErrorCode.ADJUSTMENT_NO_DIFFERENCE, "actualBalance", ErrorCode.ADJUSTMENT_NO_DIFFERENCE.title());
        }
        TransactionInput input = new TransactionInput(TransactionType.ADJUSTMENT, walletId, null, null, difference,
                "Điều chỉnh số dư", request.note(), request.transactionDate() == null ? today : request.transactionDate());
        TransactionRules.check(input, today);

        Transaction transaction = new Transaction(userId, request.clientRequestId());
        apply(transaction, input);
        transactions.saveAndFlush(transaction);
        recorder.record(userId, transaction, null, TransactionSnapshot.of(input), locked);
        return new CreatedTransaction(views.one(userId, transaction), false);
    }

    @Transactional(readOnly = true)
    public Optional<CreatedTransaction> findReplay(Long userId, UUID clientRequestId) {
        return transactions.findByClientRequest(userId, clientRequestId)
                .map(existing -> new CreatedTransaction(views.one(userId, existing), true));
    }

    @Transactional
    public TransactionResponse update(Long userId, Long id, long version, TransactionInput input) {
        Transaction transaction = find(userId, id);
        requireNotOpeningBalance(transaction);
        if (transaction.getVersion() != version) {
            throw ApiException.changedElsewhere();
        }
        if ((transaction.getType() == TransactionType.ADJUSTMENT) != (input.type() == TransactionType.ADJUSTMENT)) {
            throw typeNotAllowed("Không đổi được loại giao dịch từ hoặc sang điều chỉnh số dư.");
        }
        TransactionRules.check(input, LocalDate.now(clock));
        if (input.type() == TransactionType.ADJUSTMENT && !input.walletId().equals(transaction.getWalletId())) {
            throw ApiException.onField(ErrorCode.VALIDATION_FAILED, "walletId", "Không đổi được ví của giao dịch điều chỉnh số dư");
        }

        TransactionSnapshot before = TransactionSnapshot.of(transaction);
        TransactionSnapshot after = TransactionSnapshot.of(input);
        Map<Long, LockedWallet> locked = lockUnchanged(userId, transaction, before, after);
        requireUsableWallets(input, locked, Set.copyOf(before.walletIds()));
        requireUsableCategory(userId, input, transaction.getCategoryId());

        apply(transaction, input);
        transactions.saveAndFlush(transaction);
        recorder.record(userId, transaction, before, after, locked);
        return views.one(userId, transaction);
    }

    /** Xoá mềm: gỡ khỏi sổ cái nhưng giữ bản ghi để hoàn tác. */
    @Transactional
    public DeletedTransactionResponse delete(Long userId, Long id) {
        Transaction transaction = find(userId, id);
        requireNotOpeningBalance(transaction);
        TransactionSnapshot before = TransactionSnapshot.of(transaction);
        Map<Long, LockedWallet> locked = lockUnchanged(userId, transaction, before);

        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        transaction.delete(now);
        transactions.saveAndFlush(transaction);
        recorder.record(userId, transaction, before, null, locked);
        return new DeletedTransactionResponse(id, AppClock.toLocal(now), AppClock.toLocal(now.plusSeconds(UNDO_SECONDS)));
    }

    /** Hoàn tác xoá. Cho phép cả khi ví hoặc danh mục đã lưu trữ, vì chỉ đưa dữ liệu về như cũ (PRD A26). */
    @Transactional
    public TransactionResponse restore(Long userId, Long id) {
        Transaction transaction = transactions.findIncludingDeleted(id, userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (transaction.getDeletedAt() == null) {
            throw new ApiException(ErrorCode.TRANSACTION_NOT_DELETED);
        }
        TransactionSnapshot after = TransactionSnapshot.of(transaction);
        Map<Long, LockedWallet> locked = lockUnchanged(userId, transaction, after);

        transaction.restore();
        transactions.saveAndFlush(transaction);
        recorder.record(userId, transaction, null, after, locked);
        return views.one(userId, transaction);
    }

    private Transaction find(Long userId, Long id) {
        return transactions.findByIdAndUserId(id, userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    /**
     * Khoá ví rồi kiểm tra giao dịch chưa bị sửa trong lúc chờ khoá. {@code @Version} một mình không đủ: nếu lần sửa này
     * trùng với dữ liệu cũ thì Hibernate không ghi gì, không phát hiện xung đột, và sổ cái sẽ bị ghi theo dữ liệu cũ.
     */
    private Map<Long, LockedWallet> lockUnchanged(Long userId, Transaction transaction, TransactionSnapshot... snapshots) {
        Map<Long, LockedWallet> locked = ledger.lockWallets(userId,
                Stream.of(snapshots).flatMap(snapshot -> snapshot.walletIds().stream()).collect(Collectors.toSet()));
        if (!Objects.equals(transactions.findCurrentVersion(transaction.getId(), userId).orElse(null), transaction.getVersion())) {
            throw ApiException.changedElsewhere();
        }
        return locked;
    }

    private static void apply(Transaction transaction, TransactionInput input) {
        transaction.setDetails(input.type(), input.walletId(), input.toWalletId(), input.categoryId(), input.amount(),
                input.title(), input.note(), input.transactionDate());
    }

    /** Ví phải của người dùng; ví đã lưu trữ chỉ dùng được nếu giao dịch vốn đã ở ví đó. */
    private static void requireUsableWallets(TransactionInput input, Map<Long, LockedWallet> locked, Set<Long> alreadyUsed) {
        requireUsableWallet("walletId", input.walletId(), locked, alreadyUsed);
        if (input.toWalletId() != null) {
            requireUsableWallet("toWalletId", input.toWalletId(), locked, alreadyUsed);
        }
    }

    private static void requireUsableWallet(String field, Long walletId, Map<Long, LockedWallet> locked, Set<Long> alreadyUsed) {
        LockedWallet wallet = locked.get(walletId);
        if (wallet == null) {
            throw ApiException.onField(ErrorCode.NOT_FOUND, field, "Không tìm thấy ví");
        }
        if (wallet.isArchived() && !alreadyUsed.contains(walletId)) {
            throw ApiException.onField(ErrorCode.WALLET_ARCHIVED, field, "Ví đã lưu trữ, không dùng cho giao dịch mới");
        }
    }

    private void requireUsableCategory(Long userId, TransactionInput input, Long alreadyUsed) {
        if (input.categoryId() == null) {
            return;
        }
        Category category = categories.findForUse(userId, input.categoryId())
                .orElseThrow(() -> ApiException.onField(ErrorCode.NOT_FOUND, "categoryId", "Không tìm thấy danh mục"));
        if (!category.getType().name().equals(input.type().name())) {
            throw ApiException.onField(ErrorCode.CATEGORY_TYPE_MISMATCH, "categoryId", ErrorCode.CATEGORY_TYPE_MISMATCH.title());
        }
        if (category.getStatus() == CategoryStatus.ARCHIVED && !input.categoryId().equals(alreadyUsed)) {
            throw ApiException.onField(ErrorCode.CATEGORY_ARCHIVED, "categoryId", "Danh mục đã lưu trữ, không dùng cho giao dịch mới");
        }
    }

    private static void requireNotOpeningBalance(Transaction transaction) {
        if (transaction.isOpeningBalance()) {
            throw new ApiException(ErrorCode.OPENING_BALANCE_MANAGED_BY_WALLET);
        }
    }

    private static ApiException typeNotAllowed(String message) {
        return ApiException.onField(ErrorCode.TRANSACTION_TYPE_NOT_ALLOWED, "type", message);
    }
}
