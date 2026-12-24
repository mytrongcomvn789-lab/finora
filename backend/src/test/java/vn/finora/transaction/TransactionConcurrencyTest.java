package vn.finora.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.support.MoneyFixtures;
import vn.finora.support.MutableClock;
import vn.finora.support.TestClock;
import vn.finora.transaction.dto.CreateAdjustmentRequest;
import vn.finora.transaction.dto.TransactionInput;
import vn.finora.transaction.entity.TransactionType;
import vn.finora.transaction.service.CreatedTransaction;
import vn.finora.transaction.service.TransactionCreator;
import vn.finora.transaction.service.TransactionService;
import vn.finora.user.service.UserService;
import vn.finora.wallet.dto.UpdateWalletRequest;
import vn.finora.wallet.dto.WalletResponse;
import vn.finora.wallet.entity.WalletType;
import vn.finora.wallet.service.WalletService;

@IntegrationTest
class TransactionConcurrencyTest {

    @Autowired
    private TransactionService transactions;

    @Autowired
    private TransactionCreator creator;

    @Autowired
    private WalletService wallets;

    @Autowired
    private UserService users;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate inTransaction;

    @Autowired
    private MutableClock clock;

    private final ExecutorService pool = Executors.newFixedThreadPool(8);
    private MoneyFixtures money;
    private long user;
    private long food;

    @BeforeEach
    void setUp() {
        clock.set(TestClock.START);
        money = new MoneyFixtures(jdbc);
        user = users.create("A", Browser.newEmail(), "hash").getId();
        food = money.category(user, "Ăn uống", "EXPENSE");
    }

    @AfterEach
    void reconcile() {
        pool.shutdownNow();
        money.assertReconciled(user);
    }

    private TransactionInput expense(long wallet, long amount) {
        return input(TransactionType.EXPENSE, wallet, null, food, amount);
    }

    private static TransactionInput input(TransactionType type, long wallet, Long to, Long category, long amount) {
        return new TransactionInput(type, wallet, to, category, BigDecimal.valueOf(amount).setScale(2), null, null, LocalDate.of(2026, 6, 15));
    }

    /** Chờ tất cả; mọi lỗi (kể cả deadlock) làm test hỏng. */
    private <T> List<T> runAll(List<Callable<T>> tasks) throws Exception {
        List<T> results = new ArrayList<>();
        for (Future<T> future : pool.invokeAll(tasks, 60, TimeUnit.SECONDS)) {
            results.add(future.get());
        }
        return results;
    }

    /** T-TX-6. */
    @Test
    void manyOperationsOnTheSameWalletsNeitherDeadlockNorDrift() throws Exception {
        long[] wallets = {money.wallet(user, "BANK", 1_000_000), money.wallet(user, "CASH", 0), money.wallet(user, "E_WALLET", 0)};
        List<Callable<Long>> tasks = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            long from = wallets[i % 3];
            long to = wallets[(i + 1 + i / 3 % 2) % 3]; // đủ cả sáu chiều
            int step = i;
            tasks.add(() -> {
                long id = creator.create(user, UUID.randomUUID(), input(TransactionType.TRANSFER, from, to, null, 1000 + step)).transaction().id();
                if (step % 2 == 0) {
                    transactions.update(user, id, 0, expense(to, 500));
                }
                if (step % 5 == 0) {
                    transactions.delete(user, id);
                }
                return id;
            });
        }
        assertThat(runAll(tasks)).doesNotHaveDuplicates().hasSize(50);
    }

    /** T-TX-5. */
    @Test
    void simultaneousResendsCreateOneTransaction() throws Exception {
        long wallet = money.wallet(user, "BANK", 0);
        UUID key = UUID.randomUUID();
        List<CreatedTransaction> results = runAll(Collections.nCopies(8, () -> creator.create(user, key, expense(wallet, 1000))));
        assertThat(results).extracting(result -> result.transaction().id()).containsOnly(results.getFirst().transaction().id());
        assertThat(results).filteredOn(result -> !result.replayed()).hasSize(1);
        assertThat(money.balance(wallet)).isEqualTo(-1000);
    }

    /** Hai ví khác nhau nên không chờ nhau ở khoá ví; chỉ ràng buộc unique chặn được. */
    @Test
    void resendOnAnotherWalletIsStoppedByTheUniqueConstraint() throws Exception {
        long first = money.wallet(user, "BANK", 0);
        long second = money.wallet(user, "CASH", 0);
        UUID key = UUID.randomUUID();
        Future<CreatedTransaction> resend = inTransaction.execute(status -> {
            transactions.create(user, key, expense(first, 1000));
            Future<CreatedTransaction> waiting = pool.submit(() -> creator.create(user, key, expense(second, 1000)));
            awaitBlockedOn("insert into transactions");
            return waiting;
        });
        assertThat(resend.get(10, TimeUnit.SECONDS).replayed()).isTrue();
        assertThat(money.balance(first)).isEqualTo(-1000);
        assertThat(money.balance(second)).isZero();
    }

    /**
     * Lần sửa đến sau gửi đúng dữ liệu cũ, nên Hibernate thấy không có gì để ghi và {@code @Version} không báo xung đột.
     */
    @Test
    void unchangedEditDoesNotOverwriteANewerOne() throws Exception {
        long wallet = money.wallet(user, "BANK", 0);
        long id = creator.create(user, UUID.randomUUID(), expense(wallet, 1000)).transaction().id();
        Future<?> stale = inTransaction.execute(status -> {
            transactions.update(user, id, 0, expense(wallet, 2000));
            Future<?> waiting = pool.submit(() -> transactions.update(user, id, 0, expense(wallet, 1000)));
            awaitBlockedOn("for update");
            return waiting;
        });
        assertThatThrownBy(() -> stale.get(10, TimeUnit.SECONDS)).cause()
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.CONCURRENT_MODIFICATION));
        assertThat(money.balance(wallet)).isEqualTo(-2000);
    }

    /** T-TX-10. Mỗi lần sửa ví đọc rồi ghi lại cả dòng ví, trong lúc các giao dịch cộng trừ số dư của nó. */
    @Test
    void editingAWalletDoesNotOverwriteItsBalance() throws Exception {
        long wallet = money.wallet(user, "BANK", 0);
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            String name = "Ví " + i;
            long opening = i % 8 == 0 ? 1000 + i : 0;
            tasks.add(i % 2 == 1 ? () -> creator.create(user, UUID.randomUUID(), expense(wallet, 1000)) : () -> {
                try {
                    long version = wallets.get(user, wallet).version();
                    return wallets.update(user, wallet, new UpdateWalletRequest(version, name, WalletType.BANK, null, BigDecimal.valueOf(opening)));
                } catch (ApiException e) {
                    assertThat(e.code()).isEqualTo(ErrorCode.CONCURRENT_MODIFICATION);
                    return e;
                }
            });
        }
        assertThat(runAll(tasks)).filteredOn(WalletResponse.class::isInstance).isNotEmpty();
        long opening = wallets.get(user, wallet).initialBalance().longValueExact();
        assertThat(money.balance(wallet)).isEqualTo(opening - 20_000);
    }

    /** T-TX-11. */
    @Test
    void simultaneousResendsOfAnAdjustmentReturnTheSameOne() throws Exception {
        long wallet = money.wallet(user, "BANK", 0);
        CreateAdjustmentRequest request = new CreateAdjustmentRequest(UUID.randomUUID(), new BigDecimal("70000.00"), null, null);
        List<CreatedTransaction> results = runAll(Collections.nCopies(8, () -> creator.adjust(user, wallet, request)));
        assertThat(results).extracting(result -> result.transaction().id()).containsOnly(results.getFirst().transaction().id());
        assertThat(results).filteredOn(result -> !result.replayed()).hasSize(1);
        assertThat(money.balance(wallet)).isEqualTo(70_000);
    }

    /** Giao dịch lưu xong trong lúc lệnh xoá ví chờ khoá thì ví không còn xoá được. */
    @Test
    void walletIsNotDeletedWhenATransactionArrivesFirst() throws Exception {
        long wallet = money.wallet(user, "BANK", 0);
        Future<?> deletion = inTransaction.execute(status -> {
            transactions.create(user, UUID.randomUUID(), expense(wallet, 1000));
            Future<?> waiting = pool.submit(() -> wallets.delete(user, wallet));
            awaitBlockedOn("for update");
            return waiting;
        });
        assertThatThrownBy(() -> deletion.get(10, TimeUnit.SECONDS)).cause()
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.WALLET_HAS_TRANSACTIONS));
        assertThat(money.balance(wallet)).isEqualTo(-1000);
    }

    /** Chờ tới khi có một câu lệnh như vậy đang bị khoá chặn. */
    private void awaitBlockedOn(String sql) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        // pg_stat_activity giữ nguyên ảnh chụp trong một transaction, phải xoá để đọc lại
        while (true) {
            jdbc.execute("SELECT pg_stat_clear_snapshot()");
            Integer blocked = jdbc.queryForObject(
                    "SELECT count(*) FROM pg_stat_activity WHERE wait_event_type = 'Lock' AND query ILIKE '%' || ? || '%'", Integer.class, sql);
            if (blocked > 0) {
                return;
            }
            assertThat(System.nanoTime()).as("không thấy câu lệnh nào bị chặn: " + sql).isLessThan(deadline);
            Thread.onSpinWait();
        }
    }
}
