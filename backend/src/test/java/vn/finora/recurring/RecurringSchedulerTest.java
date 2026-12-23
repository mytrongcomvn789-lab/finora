package vn.finora.recurring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static vn.finora.recurring.RecurringFixtures.URL;
import static vn.finora.recurring.RecurringFixtures.body;
import static vn.finora.recurring.RecurringFixtures.expense;
import static vn.finora.recurring.RecurringFixtures.id;
import static vn.finora.recurring.RecurringFixtures.setDate;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import vn.finora.recurring.service.RecurringExecutionService;
import vn.finora.recurring.service.RecurringScheduler;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.support.MoneyFixtures;
import vn.finora.support.MutableClock;
import vn.finora.support.TestClock;

/** Bộ lập lịch với PostgreSQL thật và đồng hồ giả (PRD A29). Bắt đầu từ thứ Hai 15/06/2026. */
@IntegrationTest
class RecurringSchedulerTest {

    private static final long START_BALANCE = 10_000_000;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    @Autowired
    private RecurringScheduler scheduler;

    @Autowired
    private RecurringExecutionService executions;

    private MoneyFixtures money;
    private RecurringFixtures recurring;
    private Browser browser;
    private long user;
    private long bank;
    private long food;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        money = new MoneyFixtures(jdbc);
        browser = Browser.registered(mvc);
        recurring = new RecurringFixtures(browser, jdbc);
        user = MoneyFixtures.userId(browser);
        bank = money.wallet(user, "BANK", START_BALANCE);
        food = money.category(user, "Ăn uống", "EXPENSE");
    }

    /** Sau mọi kịch bản: sổ cái khớp, và mỗi kỳ hoàn thành có đúng một giao dịch cùng ngày, cùng số tiền. */
    @AfterEach
    void everythingAgrees() {
        clock.set(TestClock.START);
        money.assertReconciled(user);
        assertThat(jdbc.queryForList("""
                SELECT e.id, t.id FROM (SELECT * FROM recurring_execution_logs WHERE user_id = ? AND status = 'COMPLETED') e
                FULL JOIN (SELECT * FROM transactions WHERE user_id = ? AND recurring_transaction_id IS NOT NULL) t
                  ON t.id = e.transaction_id AND t.recurring_transaction_id = e.recurring_transaction_id
                     AND t.transaction_date = e.scheduled_date AND t.amount = e.amount
                WHERE e.id IS NULL OR t.id IS NULL""", user, user)).isEmpty();
        jdbc.update("DELETE FROM recurring_transactions");
    }

    private long rule(String name, String frequency, String mode, String start) throws Exception {
        return recurring.create(expense(name, 50_000, bank, food, frequency, mode, start, null, 0));
    }

    private ResultActions confirm(long rule, long execution, String json) throws Exception {
        return browser.post(URL + "/" + rule + "/executions/" + execution + "/confirm", json);
    }

    /** Chạy đồng thời và trả về lỗi của từng việc, null nếu thành công. */
    private static List<Throwable> together(List<Callable<?>> tasks) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(tasks.size())) {
            List<Future<Throwable>> results = new ArrayList<>();
            for (Callable<?> task : tasks) {
                results.add(pool.submit(() -> {
                    start.await();
                    try {
                        task.call();
                        return null;
                    } catch (Exception e) {
                        return e;
                    }
                }));
            }
            start.countDown();
            List<Throwable> errors = new ArrayList<>();
            for (Future<Throwable> result : results) {
                errors.add(result.get(60, TimeUnit.SECONDS));
            }
            return errors;
        }
    }

    private Callable<?> run() {
        return () -> {
            scheduler.run();
            return null;
        };
    }

    @Test
    void recordsADuePeriodAsANormalTransaction() throws Exception {
        long rule = rule("Ăn trưa", "DAILY", "AUTO", "2026-06-15");
        long later = rule("Chưa tới", "DAILY", "AUTO", "2026-06-16");
        scheduler.run();
        long transaction = id(recurring.executions(rule).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].status").value("COMPLETED")).andExpect(jsonPath("$.items[0].amount").value("50000.00"))
                .andExpect(jsonPath("$.items[0].processedAt").value("2026-06-15T10:00:00+07:00")), "$.items[0].transactionId");
        browser.get("/api/v1/transactions/" + transaction).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Ăn trưa")).andExpect(jsonPath("$.note").value("Ghi chú"))
                .andExpect(jsonPath("$.transactionDate").value("2026-06-15")).andExpect(jsonPath("$.recurringTransactionId").value(rule));
        assertThat(recurring.history(later)).isEmpty();
        assertThat(money.balance(bank)).isEqualTo(START_BALANCE - 50_000);

        // Giao dịch đã xoá thì lịch sử không dẫn tới nó nữa, và bộ lập lịch không tạo lại
        browser.delete("/api/v1/transactions/" + transaction).andExpect(status().isOk());
        scheduler.run();
        recurring.executions(rule).andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.items[0].transactionId").value(nullValue()));
        browser.post("/api/v1/transactions/" + transaction + "/restore", "{}").andExpect(status().isOk());
    }

    /** T-REC-1. */
    @Test
    void runningAgainOrInParallelNeverDuplicates() throws Exception {
        List<Long> rules = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            rules.add(rule("Quy tắc " + i, "DAILY", "AUTO", "2026-06-15"));
        }
        scheduler.run();
        scheduler.run();
        setDate(clock, "2026-06-21");
        assertThat(together(List.of(run(), run(), run(), run()))).containsOnlyNulls();
        scheduler.run();
        for (long rule : rules) {
            assertThat(recurring.transactionDates(rule)).containsExactly(
                    "2026-06-15", "2026-06-16", "2026-06-17", "2026-06-18", "2026-06-19", "2026-06-20", "2026-06-21");
        }
        assertThat(money.balance(bank)).isEqualTo(START_BALANCE - 5 * 7 * 50_000);
    }

    /** T-REC-2. */
    @Test
    void catchesUpEveryMissedPeriodOnce() throws Exception {
        long daily = rule("Hằng ngày", "DAILY", "AUTO", "2026-06-15");
        long monthly = rule("Hằng tháng", "MONTHLY", "AUTO", "2026-06-20");
        long confirm = rule("Chờ xác nhận", "WEEKLY", "CONFIRM", "2026-06-15");
        setDate(clock, "2026-07-25"); // 40 ngày sau
        scheduler.run();
        scheduler.run();
        assertThat(recurring.transactionDates(daily))
                .containsExactlyElementsOf(LocalDate.of(2026, 6, 15).datesUntil(LocalDate.of(2026, 7, 26)).map(LocalDate::toString).toList());
        assertThat(recurring.transactionDates(monthly)).containsExactly("2026-06-20", "2026-07-20");
        assertThat(recurring.nextRunDate(monthly)).isEqualTo("2026-08-20");
        // Kỳ bù đã quá hạn xác nhận thì không hỏi nữa
        assertThat(recurring.history(confirm)).containsExactly("2026-06-15 EXPIRED", "2026-06-22 EXPIRED", "2026-06-29 EXPIRED",
                "2026-07-06 EXPIRED", "2026-07-13 EXPIRED", "2026-07-20 PENDING_CONFIRMATION");
        assertThat(money.balance(bank)).isEqualTo(START_BALANCE - 43 * 50_000);
    }

    /** T-REC-3. */
    @Test
    void pausedRuleCreatesNothingAndIsNotCaughtUp() throws Exception {
        long rule = rule("Hằng ngày", "DAILY", "AUTO", "2026-06-15");
        scheduler.run();
        recurring.act(rule, "pause").andExpect(status().isOk());
        setDate(clock, "2026-06-20");
        scheduler.run();
        recurring.act(rule, "resume").andExpect(status().isOk()).andExpect(jsonPath("$.nextRunDate").value("2026-06-20"));
        scheduler.run();
        assertThat(recurring.transactionDates(rule)).containsExactly("2026-06-15", "2026-06-20");
    }

    @Test
    void resumingAfterTheEndDateEndsTheRule() throws Exception {
        long rule = recurring.create(expense("Khoá học", 50_000, bank, food, "DAILY", "AUTO", "2026-06-15", "2026-06-18", 0));
        recurring.act(rule, "pause").andExpect(status().isOk());
        setDate(clock, "2026-06-19");
        recurring.act(rule, "resume").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ENDED"));
    }

    /** T-REC-4. */
    @Test
    void pendingPeriodExpiresWhenTheNextOneIsDueOrAfterSevenDays() throws Exception {
        long daily = rule("Hằng ngày", "DAILY", "CONFIRM", "2026-06-15");
        long monthly = rule("Hằng tháng", "MONTHLY", "CONFIRM", "2026-06-15");
        scheduler.run();
        recurring.executions(daily).andExpect(jsonPath("$.items[0].expiresOn").value("2026-06-16")).andExpect(jsonPath("$.items[0].processedAt").value(nullValue()));
        recurring.executions(monthly).andExpect(jsonPath("$.items[0].expiresOn").value("2026-06-22"));
        recurring.get(monthly).andExpect(jsonPath("$.pendingCount").value(1));
        assertThat(money.balance(bank)).isEqualTo(START_BALANCE);

        setDate(clock, "2026-06-16");
        long first = recurring.latestExecution(daily);
        // Quá hạn theo ngày là từ chối, kể cả khi bộ lập lịch chưa kịp chạy
        confirm(daily, first, "{}").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EXECUTION_NOT_PENDING"));
        recurring.get(daily).andExpect(jsonPath("$.pendingCount").value(0));
        scheduler.run();
        assertThat(recurring.history(daily)).containsExactly("2026-06-15 EXPIRED", "2026-06-16 PENDING_CONFIRMATION");

        setDate(clock, "2026-06-21");
        scheduler.run();
        assertThat(recurring.history(monthly)).containsExactly("2026-06-15 PENDING_CONFIRMATION");
        // Tạm dừng quy tắc thì kỳ đang chờ vẫn hết hạn như thường
        recurring.act(monthly, "pause").andExpect(status().isOk());
        setDate(clock, "2026-06-22");
        scheduler.run();
        assertThat(recurring.history(monthly)).containsExactly("2026-06-15 EXPIRED");
        confirm(monthly, recurring.latestExecution(monthly), "{}").andExpect(status().isConflict());
        assertThat(money.balance(bank)).isEqualTo(START_BALANCE);
    }

    @Test
    void confirmingRecordsTheActualAmountOnTheScheduledDate() throws Exception {
        long rule = rule("Tiền điện", "MONTHLY", "CONFIRM", "2026-06-15");
        scheduler.run();
        long execution = recurring.latestExecution(rule);
        setDate(clock, "2026-06-18");
        confirm(rule, execution, "{\"amount\": \"0\"}").andExpect(status().isBadRequest());
        confirm(rule, execution, "{\"amount\": \"62000\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.execution.status").value("COMPLETED")).andExpect(jsonPath("$.execution.amount").value("62000.00"))
                .andExpect(jsonPath("$.transaction.amount").value("62000.00")).andExpect(jsonPath("$.transaction.transactionDate").value("2026-06-15"))
                .andExpect(jsonPath("$.transaction.recurringTransactionId").value(rule));
        confirm(rule, execution, "{}").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EXECUTION_NOT_PENDING"));
        recurring.act(rule, "executions/" + execution + "/skip").andExpect(status().isConflict());
        assertThat(money.balance(bank)).isEqualTo(START_BALANCE - 62_000);
        recurring.get(rule).andExpect(jsonPath("$.amount").value("50000.00")).andExpect(jsonPath("$.pendingCount").value(0));

        setDate(clock, "2026-07-15");
        scheduler.run();
        long next = recurring.latestExecution(rule);
        recurring.act(rule, "executions/" + next + "/skip").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SKIPPED"));
        confirm(rule, next, "{}").andExpect(status().isConflict());
        assertThat(recurring.history(rule)).containsExactly("2026-06-15 COMPLETED", "2026-07-15 SKIPPED");
    }

    @Test
    void failedConfirmationStaysPending() throws Exception {
        long savings = money.wallet(user, "SAVINGS", 10_000);
        long rule = recurring.create(body("Rút tiết kiệm", "TRANSFER", 50_000, savings, bank, null, "MONTHLY", "CONFIRM", "2026-06-15", null, 0));
        scheduler.run();
        long execution = recurring.latestExecution(rule);
        confirm(rule, execution, "{}").andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("SAVINGS_BALANCE_NEGATIVE"));
        money.archiveWallet(bank);
        confirm(rule, execution, "{\"amount\": \"5000\"}").andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("WALLET_ARCHIVED"));
        assertThat(recurring.history(rule)).containsExactly("2026-06-15 PENDING_CONFIRMATION");
        browser.post("/api/v1/wallets/" + bank + "/unarchive", "{}").andExpect(status().isOk());
        confirm(rule, execution, "{\"amount\": \"10000\"}").andExpect(status().isOk());
        assertThat(money.balance(savings)).isZero();
    }

    /** T-REC-5. */
    @Test
    void monthEndRulesReturnToThe31st() throws Exception {
        setDate(clock, "2027-12-31");
        long monthly = rule("Cuối tháng", "MONTHLY", "AUTO", "2027-12-31");
        setDate(clock, "2028-02-29");
        long yearly = rule("Năm nhuận", "YEARLY", "AUTO", "2028-02-29");
        setDate(clock, "2028-04-30");
        scheduler.run();
        assertThat(recurring.transactionDates(monthly)).containsExactly("2027-12-31", "2028-01-31", "2028-02-29", "2028-03-31", "2028-04-30");
        assertThat(recurring.nextRunDate(monthly)).isEqualTo("2028-05-31");
        assertThat(recurring.nextRunDate(yearly)).isEqualTo("2029-02-28");
    }

    /** T-REC-6. */
    @Test
    void archivedWalletOrCategoryFailsThePeriodButNotTheRule() throws Exception {
        long cash = money.wallet(user, "CASH", 0);
        long automatic = recurring.create(expense("Tự động", 50_000, cash, food, "DAILY", "AUTO", "2026-06-15", null, 0));
        long confirmed = recurring.create(expense("Chờ xác nhận", 50_000, cash, food, "DAILY", "CONFIRM", "2026-06-15", null, 0));
        long savings = money.wallet(user, "SAVINGS", 60_000);
        long overdraft = recurring.create(body("Rút dần", "TRANSFER", 50_000, savings, bank, null, "DAILY", "AUTO", "2026-06-15", "2026-06-16", 0));
        money.archiveWallet(cash);
        scheduler.run();
        for (long rule : new long[] {automatic, confirmed}) {
            recurring.executions(rule).andExpect(jsonPath("$.items[0].status").value("FAILED"))
                    .andExpect(jsonPath("$.items[0].failureReason").value("Ví đã lưu trữ, không dùng cho giao dịch mới"))
                    .andExpect(jsonPath("$.items[0].transactionId").value(nullValue()));
            assertThat(recurring.nextRunDate(rule)).isEqualTo("2026-06-16");
        }
        assertThat(money.balance(cash)).isZero();

        browser.post("/api/v1/wallets/" + cash + "/unarchive", "{}").andExpect(status().isOk());
        setDate(clock, "2026-06-16");
        scheduler.run();
        assertThat(recurring.history(automatic)).containsExactly("2026-06-15 FAILED", "2026-06-16 COMPLETED");
        assertThat(recurring.history(overdraft)).containsExactly("2026-06-15 COMPLETED", "2026-06-16 FAILED");
        assertThat(recurring.statusOf(overdraft)).isEqualTo("ENDED");
        assertThat(money.balance(savings)).isEqualTo(10_000);

        browser.post("/api/v1/categories/" + food + "/archive", "{}").andExpect(status().isOk());
        setDate(clock, "2026-06-17");
        scheduler.run();
        recurring.executions(automatic).andExpect(jsonPath("$.items[0].failureReason").value("Danh mục đã lưu trữ, không dùng cho giao dịch mới"));
    }

    /** T-REC-7. Ràng buộc tạm trong database đóng vai lỗi mà code không lường trước. */
    @Test
    void unexpectedErrorDoesNotBlockOtherRulesOrLoopForever() throws Exception {
        long broken = rule("Lỗi bất ngờ", "DAILY", "AUTO", "2026-06-15");
        long healthy = rule("Bình thường", "DAILY", "AUTO", "2026-06-15");
        jdbc.execute("ALTER TABLE transactions ADD CONSTRAINT ck_test_unexpected CHECK (title <> 'Lỗi bất ngờ') NOT VALID");
        try {
            scheduler.run();
        } finally {
            jdbc.execute("ALTER TABLE transactions DROP CONSTRAINT ck_test_unexpected");
        }
        assertThat(recurring.history(broken)).isEmpty();
        assertThat(recurring.history(healthy)).containsExactly("2026-06-15 COMPLETED");
        scheduler.run();
        assertThat(recurring.history(broken)).containsExactly("2026-06-15 COMPLETED");
    }

    /** T-REC-8. */
    @Test
    void confirmingWhileTheSchedulerRunsNeitherDeadlocksNorDuplicates() throws Exception {
        List<Callable<?>> tasks = new ArrayList<>(List.of(run(), run()));
        List<Long> rules = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            rules.add(rule("Quy tắc " + i, "MONTHLY", "CONFIRM", "2026-06-15"));
        }
        scheduler.run();
        for (long rule : rules) {
            long execution = recurring.latestExecution(rule);
            // Chuyển sang tự ghi hằng ngày trong lúc kỳ cũ còn chờ: hôm sau cả hai cùng ghi vào một ví
            browser.put(URL + "/" + rule, expense("Quy tắc", 50_000, bank, food, "DAILY", "AUTO", "2026-06-15", null, recurring.version(rule)))
                    .andExpect(status().isOk());
            tasks.add(() -> executions.confirm(user, rule, execution, null));
            tasks.add(() -> executions.confirm(user, rule, execution, null));
        }
        setDate(clock, "2026-06-17");
        List<Throwable> errors = together(tasks);
        assertThat(errors.subList(0, 2)).containsOnlyNulls();
        assertThat(errors.stream().filter(error -> error != null).map(Throwable::getMessage).toList())
                .hasSize(rules.size()).containsOnly("Kỳ này không còn chờ xác nhận");
        scheduler.run(); // quy tắc đang bị khoá thì lượt trước có thể đã bỏ qua
        for (long rule : rules) {
            assertThat(recurring.transactionDates(rule)).containsExactly("2026-06-15", "2026-06-16", "2026-06-17");
        }
        assertThat(money.balance(bank)).isEqualTo(START_BALANCE - 18 * 50_000);
    }
}
