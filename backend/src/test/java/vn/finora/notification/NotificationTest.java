package vn.finora.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import vn.finora.auth.service.PasswordResetTokens;
import vn.finora.common.time.AppClock;
import vn.finora.config.AsyncConfig;
import vn.finora.notification.repository.NotificationRepository;
import vn.finora.recurring.service.RecurringScheduler;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.support.MoneyFixtures;
import vn.finora.support.MutableClock;
import vn.finora.support.TestClock;
import vn.finora.user.service.PasswordChangedEvent;

/** Hôm nay là thứ Hai 15/06/2026. Thông báo được ghi ở luồng nền nên {@link #sent()} chờ luồng đó làm xong. */
@IntegrationTest
class NotificationTest {

    private static final String URL = "/api/v1/notifications";
    private static final String TRANSACTIONS = "/api/v1/transactions";
    private static final String BUDGETS = "/api/v1/budgets";
    private static final String GOALS = "/api/v1/savings-goals";
    private static final String RECURRING = "/api/v1/recurring-transactions";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    @Autowired
    private RecurringScheduler scheduler;

    @Autowired
    private PasswordResetTokens tokens;

    @Autowired
    private NotificationRepository repository;

    @Autowired
    private TransactionTemplate inTransaction;

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    @Qualifier(AsyncConfig.NOTIFICATION_EXECUTOR)
    private ThreadPoolTaskExecutor executor;

    private MoneyFixtures money;
    private String email;
    private Browser browser;
    private long user;
    private long bank;
    private long food;
    private long shopping;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        money = new MoneyFixtures(jdbc);
        browser = new Browser(mvc);
        email = Browser.newEmail();
        browser.register(email).andExpect(status().isCreated());
        user = MoneyFixtures.userId(browser);
        bank = money.wallet(user, "BANK", 50_000_000);
        food = money.category(user, "Ăn uống", "EXPENSE");
        shopping = money.category(user, "Mua sắm", "EXPENSE");
    }

    @AfterEach
    void cleanUp() {
        clock.set(TestClock.START);
        jdbc.update("DELETE FROM recurring_transactions");
    }

    private void setDate(String date) {
        clock.set(LocalDate.parse(date).atTime(LocalTime.of(10, 0)).atZone(AppClock.ZONE).toInstant());
    }

    /** Loại và nội dung các thông báo của người dùng, cũ nhất trước. */
    private List<String> sent() throws Exception {
        drain();
        return jdbc.queryForList("SELECT type || ' ' || replace(body, chr(160), ' ') FROM notifications WHERE user_id = ? ORDER BY id",
                String.class, user);
    }

    private List<String> sentTypes() throws Exception {
        return sent().stream().map(text -> text.substring(0, text.indexOf(' '))).toList();
    }

    /** Chỉ có một luồng, nên việc rỗng này xong thì mọi thông báo trước nó cũng xong. */
    private void drain() throws Exception {
        executor.submit(() -> { }).get();
    }

    private static long id(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private static String expenseBody(long wallet, long category, long amount, String date) {
        return """
                {"clientRequestId": "%s", "version": 0, "type": "EXPENSE", "walletId": %d, "categoryId": %d, "amount": "%d", "transactionDate": "%s"}"""
                .formatted(UUID.randomUUID(), wallet, category, amount, date);
    }

    private long spend(long category, long amount, String date) throws Exception {
        return id(browser.post(TRANSACTIONS, expenseBody(bank, category, amount, date)).andExpect(status().isCreated()));
    }

    private long budget(String name, Long category, long amount) throws Exception {
        return id(browser.post(BUDGETS, """
                {"name": "%s", "categoryId": %s, "amount": "%d", "period": "MONTHLY", "startDate": "2026-05-01"}"""
                .formatted(name, category, amount)).andExpect(status().isCreated()));
    }

    private long rule(String name, String mode, String start, long wallet) throws Exception {
        return id(browser.post(RECURRING, """
                {"name": "%s", "type": "EXPENSE", "amount": "450000", "walletId": %d, "categoryId": %d, "frequency": "MONTHLY",
                 "mode": "%s", "startDate": "%s"}""".formatted(name, wallet, food, mode, start)).andExpect(status().isCreated()));
    }

    private void settings(boolean budget, boolean goal, boolean recurring) throws Exception {
        browser.put("/api/v1/settings", """
                {"theme": "SYSTEM", "dateFormat": "YYYY_MM_DD", "numberFormat": "COMMA_GROUPING",
                 "notifications": {"BUDGET": %s, "GOAL": %s, "RECURRING": %s}}""".formatted(budget, goal, recurring))
                .andExpect(status().isOk());
    }

    // --- Ngân sách (T-BUD-3) ---

    @Test
    void eachBudgetThresholdIsAnnouncedOncePerPeriod() throws Exception {
        long budget = budget("Ăn uống tháng", food, 1_000_000);
        spend(food, 799_999, "2026-06-15");
        assertThat(sent()).isEmpty();
        spend(food, 50_001, "2026-06-15");
        String near = "BUDGET_NEAR_LIMIT Ngân sách \"Ăn uống tháng\" đã dùng 85%. Đã chi 850.000 ₫ trên 1.000.000 ₫, còn 150.000 ₫.";
        assertThat(sent()).containsExactly(near);
        spend(food, 10_000, "2026-06-15");
        assertThat(sent()).containsExactly(near);

        long last = spend(food, 340_000, "2026-06-15");
        String exceeded = "BUDGET_EXCEEDED Ngân sách \"Ăn uống tháng\" đã hết. Đã chi 1.200.000 ₫ trên 1.000.000 ₫, vượt 200.000 ₫.";
        assertThat(sent()).containsExactly(near, exceeded);
        browser.get(URL).andExpect(jsonPath("$.items[0].link").value("/budgets/" + budget));

        // Giảm rồi tăng lại trong cùng kỳ thì không báo thêm
        browser.delete(TRANSACTIONS + "/" + last).andExpect(status().isOk());
        spend(food, 400_000, "2026-06-15");
        assertThat(sent()).hasSize(2);

        setDate("2026-07-01");
        spend(food, 900_000, "2026-07-01");
        assertThat(sentTypes()).containsExactly("BUDGET_NEAR_LIMIT", "BUDGET_EXCEEDED", "BUDGET_NEAR_LIMIT");
    }

    @Test
    void jumpingPastBothThresholdsAnnouncesOnlyTheHigherOne() throws Exception {
        budget("Ăn uống tháng", food, 1_000_000);
        spend(food, 1_000_000, "2026-06-15");
        assertThat(sent()).containsExactly("BUDGET_EXCEEDED Ngân sách \"Ăn uống tháng\" đã hết. Đã chi 1.000.000 ₫ trên 1.000.000 ₫.");
    }

    @Test
    void onlyBudgetsTheExpenseCountsTowardsAreAnnounced() throws Exception {
        spend(food, 900_000, "2026-06-10");
        budget("Ăn uống tháng", food, 1_000_000);
        budget("Tổng chi", null, 1_000_000);
        // Ngân sách Ăn uống vốn đã 90%, nhưng khoản này không thuộc nó
        spend(shopping, 1_000, "2026-06-15");
        assertThat(sent()).singleElement().asString().startsWith("BUDGET_NEAR_LIMIT Ngân sách \"Tổng chi\" đã dùng 90%.");
    }

    @Test
    void backdatedExpenseInAPastPeriodIsNotAnnounced() throws Exception {
        budget("Ăn uống tháng", food, 1_000_000);
        spend(food, 5_000_000, "2026-05-31");
        assertThat(sent()).isEmpty();
    }

    @Test
    void editsAreAnnouncedOnlyWhenTheyAddSpending() throws Exception {
        long transaction = spend(food, 990_000, "2026-06-15");
        budget("Ăn uống tháng", food, 1_000_000);
        browser.put(TRANSACTIONS + "/" + transaction, expenseBody(bank, food, 900_000, "2026-06-15")).andExpect(status().isOk());
        assertThat(sent()).isEmpty();

        budget("Mua sắm tháng", shopping, 1_000_000);
        browser.put(TRANSACTIONS + "/" + transaction, expenseBody(bank, shopping, 900_000, "2026-06-15").replace("\"version\": 0", "\"version\": 1"))
                .andExpect(status().isOk());
        assertThat(sent()).singleElement().asString().startsWith("BUDGET_NEAR_LIMIT Ngân sách \"Mua sắm tháng\"");
    }

    @Test
    void rejectedTransactionAnnouncesNothing() throws Exception {
        budget("Ăn uống tháng", food, 1_000_000);
        long savings = money.wallet(user, "SAVINGS", 1_000);
        browser.post(TRANSACTIONS, expenseBody(savings, food, 5_000_000, "2026-06-15")).andExpect(status().isUnprocessableContent());
        assertThat(sent()).isEmpty();
    }

    // --- Mục tiêu (T-SAV-5) ---

    private long goal(String name, long target) throws Exception {
        return id(browser.post(GOALS, """
                {"name": "%s", "targetAmount": "%d", "startDate": "2026-06-01"}""".formatted(name, target)).andExpect(status().isCreated()));
    }

    private void contribute(long goal, String action, String wallet, long amount) throws Exception {
        browser.post(GOALS + "/" + goal + "/" + action, """
                {"clientRequestId": "%s", "%s": %d, "amount": "%d", "contributionDate": "2026-06-15"}"""
                .formatted(UUID.randomUUID(), wallet, bank, amount)).andExpect(status().isCreated());
    }

    private void updateGoal(long goal, String name, long target, String statusJson) throws Exception {
        long version = ((Number) JsonPath.read(browser.get(GOALS + "/" + goal).andReturn().getResponse().getContentAsString(), "$.version")).longValue();
        browser.put(GOALS + "/" + goal, """
                {"name": "%s", "targetAmount": "%d", "startDate": "2026-06-01", "version": %d%s}""".formatted(name, target, version, statusJson))
                .andExpect(status().isOk());
    }

    @Test
    void reachingAGoalIsAnnouncedOnce() throws Exception {
        long goal = goal("Mua laptop", 1_000_000);
        contribute(goal, "contributions", "sourceWalletId", 999_999);
        assertThat(sent()).isEmpty();
        contribute(goal, "contributions", "sourceWalletId", 1);
        assertThat(sent()).containsExactly("GOAL_COMPLETED Bạn đã tiết kiệm đủ 1.000.000 ₫ cho mục tiêu \"Mua laptop\".");

        contribute(goal, "withdrawals", "destinationWalletId", 500_000);
        updateGoal(goal, "Mua laptop", 1_000_000, ", \"status\": \"IN_PROGRESS\"");
        contribute(goal, "contributions", "sourceWalletId", 500_000);
        browser.get(GOALS + "/" + goal).andExpect(jsonPath("$.status").value("COMPLETED"));
        assertThat(sent()).hasSize(1);
        browser.get(URL).andExpect(jsonPath("$.items[0].link").value("/goals/" + goal));
    }

    @Test
    void loweringTheTargetAnnouncesButMarkingByHandDoesNot() throws Exception {
        long lowered = goal("Du lịch", 1_000_000);
        contribute(lowered, "contributions", "sourceWalletId", 600_000);
        updateGoal(lowered, "Du lịch", 500_000, "");
        browser.post(GOALS + "/" + goal("Quỹ dự phòng", 1_000_000) + "/complete", "{}").andExpect(status().isOk());
        assertThat(sent()).containsExactly("GOAL_COMPLETED Bạn đã tiết kiệm đủ 500.000 ₫ cho mục tiêu \"Du lịch\".");
    }

    // --- Định kỳ ---

    @Test
    void tomorrowsPeriodIsAnnouncedOnceHoweverOftenTheSchedulerRuns() throws Exception {
        rule("Tiền nhà", "AUTO", "2026-06-16", bank);
        rule("Tiền điện", "CONFIRM", "2026-06-16", bank);
        rule("Còn lâu", "AUTO", "2026-06-17", bank);
        browser.post(RECURRING + "/" + rule("Tạm dừng", "AUTO", "2026-06-16", bank) + "/pause", "{}").andExpect(status().isOk());
        scheduler.run();
        scheduler.run();
        assertThat(sent()).containsExactly(
                "RECURRING_UPCOMING \"Tiền nhà\" (450.000 ₫) sẽ được ghi vào ngày 16/06/2026.",
                "RECURRING_UPCOMING \"Tiền điện\" (450.000 ₫) sẽ chờ bạn xác nhận vào ngày 16/06/2026.");
    }

    @Test
    void pendingPeriodIsAnnouncedAndAgainWhenItExpires() throws Exception {
        long rule = rule("Tiền điện", "CONFIRM", "2026-06-15", bank);
        rule("Tiền nhà", "AUTO", "2026-06-15", bank);
        scheduler.run();
        String pending = "RECURRING_PENDING_CONFIRMATION Xác nhận \"Tiền điện\" (450.000 ₫) của kỳ 15/06/2026 trước ngày 22/06/2026.";
        assertThat(sent()).containsExactly(pending);

        setDate("2026-06-22");
        scheduler.run();
        scheduler.run();
        assertThat(sent()).hasSize(2).last().asString()
                .startsWith("RECURRING_EXPIRED Kỳ 15/06/2026 của \"Tiền điện\" (450.000 ₫) không được ghi vì quá hạn xác nhận.");
        assertThat(jdbc.queryForObject("SELECT status FROM recurring_execution_logs WHERE recurring_transaction_id = ?", String.class, rule))
                .isEqualTo("EXPIRED");
        browser.get(URL).andExpect(jsonPath("$.items[0].link").value("/recurring/" + rule));
    }

    @Test
    void missedPeriodThatIsAlreadyTooLateIsAnnouncedAsExpired() throws Exception {
        rule("Tiền điện", "CONFIRM", "2026-06-15", bank);
        setDate("2026-06-30");
        scheduler.run();
        assertThat(sentTypes()).containsExactly("RECURRING_EXPIRED");
    }

    /** T-REC-6. */
    @Test
    void failedPeriodIsAnnouncedWithItsReason() throws Exception {
        rule("Tiền nhà", "AUTO", "2026-06-15", bank);
        money.archiveWallet(bank);
        scheduler.run();
        assertThat(sent()).containsExactly("RECURRING_FAILED Kỳ 15/06/2026 của \"Tiền nhà\" (450.000 ₫) không được ghi. "
                + "Lý do: Ví đã lưu trữ, không dùng cho giao dịch mới");
    }

    // --- Tài khoản, tuỳ chọn, chống trùng ---

    @Test
    void everyPasswordChangeIsAnnounced() throws Exception {
        for (String[] change : new String[][] {{Browser.PASSWORD, "matkhau456"}, {"matkhau456", "matkhau789"}}) {
            browser.put("/api/v1/users/me/password", """
                    {"currentPassword": "%s", "newPassword": "%s", "confirmPassword": "%s"}""".formatted(change[0], change[1], change[1]))
                    .andExpect(status().is2xxSuccessful());
        }
        String token = tokens.issue(email, "10.0.0.1").orElseThrow();
        browser.post("/api/v1/auth/reset-password", """
                {"token": "%s", "newPassword": "matkhau000", "confirmPassword": "matkhau000"}""".formatted(token))
                .andExpect(status().is2xxSuccessful());
        assertThat(sentTypes()).containsExactly("ACCOUNT_PASSWORD_CHANGED", "ACCOUNT_PASSWORD_CHANGED", "ACCOUNT_PASSWORD_RESET");
    }

    @Test
    void groupsTurnedOffAreSilentAndFormatsFollowTheSettings() throws Exception {
        settings(false, false, false);
        budget("Ăn uống tháng", food, 1_000_000);
        spend(food, 850_000, "2026-06-15");
        contribute(goal("Du lịch", 1_000), "contributions", "sourceWalletId", 1_000);
        rule("Tiền điện", "CONFIRM", "2026-06-15", bank);
        scheduler.run();
        assertThat(sent()).isEmpty();

        settings(true, true, true);
        spend(food, 200_000, "2026-06-15");
        rule("Tiền nước", "CONFIRM", "2026-06-15", bank);
        scheduler.run();
        assertThat(sent()).containsExactly(
                "BUDGET_EXCEEDED Ngân sách \"Ăn uống tháng\" đã hết. Đã chi 1,050,000 ₫ trên 1,000,000 ₫, vượt 50,000 ₫.",
                "RECURRING_PENDING_CONFIRMATION Xác nhận \"Tiền nước\" (450,000 ₫) của kỳ 2026-06-15 trước ngày 2026-06-22.");
    }

    @Test
    void nothingIsAnnouncedWhenTheTransactionRollsBack() throws Exception {
        inTransaction.executeWithoutResult(status -> {
            events.publishEvent(new PasswordChangedEvent(user));
            status.setRollbackOnly();
        });
        assertThat(sent()).isEmpty();
        inTransaction.executeWithoutResult(status -> events.publishEvent(new PasswordChangedEvent(user)));
        assertThat(sentTypes()).containsExactly("ACCOUNT_PASSWORD_CHANGED");
    }

    private int insert(long userId, String dedupKey) {
        return inTransaction.execute(status ->
                repository.insertIfNew(userId, "GOAL_COMPLETED", "Tiêu đề", "Nội dung", null, dedupKey, clock.instant()));
    }

    /** T-NOTI-1. */
    @Test
    void sameDedupKeyIsStoredOncePerUser() throws Exception {
        long other = MoneyFixtures.userId(Browser.registered(mvc));
        assertThat(insert(user, "goal-completed:1")).isEqualTo(1);
        assertThat(insert(user, "goal-completed:1")).isZero();
        assertThat(insert(other, "goal-completed:1")).isEqualTo(1);
        assertThat(insert(user, null)).isEqualTo(1);
        assertThat(insert(user, null)).isEqualTo(1);
        assertThat(sent()).hasSize(3);
    }

    // --- API ---

    @Test
    void listIsNewestFirstAndCanBeFilteredAndPaged() throws Exception {
        for (int n = 0; n < 3; n++) {
            insert(user, "goal-completed:" + n);
        }
        List<Integer> ids = JsonPath.read(browser.get(URL + "?size=2").andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3)).andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items[0].type").value("GOAL_COMPLETED")).andExpect(jsonPath("$.items[0].isRead").value(false))
                .andExpect(jsonPath("$.items[0].createdAt").value("2026-06-15T10:00:00+07:00"))
                .andReturn().getResponse().getContentAsString(), "$.items[*].id");
        assertThat(ids).hasSize(2).isSortedAccordingTo((a, b) -> b - a);

        browser.patch(URL + "/" + ids.getFirst() + "/read").andExpect(status().isOk()).andExpect(jsonPath("$.isRead").value(true));
        browser.get(URL + "?isRead=true").andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.items[0].id").value(ids.getFirst()));
        browser.get(URL + "?isRead=false").andExpect(jsonPath("$.totalElements").value(2));
        browser.get(URL + "?size=101").andExpect(status().isBadRequest());
    }

    @Test
    void readingIsIdempotentAndUpdatesTheCount() throws Exception {
        for (int n = 0; n < 3; n++) {
            insert(user, "goal-completed:" + n);
        }
        long id = jdbc.queryForObject("SELECT min(id) FROM notifications WHERE user_id = ?", Long.class, user);
        browser.get(URL + "/unread-count").andExpect(jsonPath("$.count").value(3));
        browser.patch(URL + "/" + id + "/read").andExpect(status().isOk());
        String readAt = jdbc.queryForObject("SELECT read_at::text FROM notifications WHERE id = ?", String.class, id);
        setDate("2026-06-16");
        browser.patch(URL + "/" + id + "/read").andExpect(status().isOk()).andExpect(jsonPath("$.isRead").value(true));
        assertThat(jdbc.queryForObject("SELECT read_at::text FROM notifications WHERE id = ?", String.class, id)).isEqualTo(readAt);
        browser.get(URL + "/unread-count").andExpect(jsonPath("$.count").value(2));

        browser.patch(URL + "/read-all").andExpect(status().isOk()).andExpect(jsonPath("$.updated").value(2));
        browser.patch(URL + "/read-all").andExpect(jsonPath("$.updated").value(0));
        browser.get(URL + "/unread-count").andExpect(jsonPath("$.count").value(0));
    }

    /** T-AUTH-5. */
    @Test
    void anotherUsersNotificationsAreOutOfReach() throws Exception {
        insert(user, "goal-completed:1");
        long id = jdbc.queryForObject("SELECT id FROM notifications WHERE user_id = ?", Long.class, user);
        Browser other = Browser.registered(mvc);
        other.get(URL).andExpect(jsonPath("$.totalElements").value(0));
        other.get(URL + "/unread-count").andExpect(jsonPath("$.count").value(0));
        other.patch(URL + "/" + id + "/read").andExpect(status().isNotFound());
        other.patch(URL + "/read-all").andExpect(jsonPath("$.updated").value(0));
        browser.get(URL + "/unread-count").andExpect(jsonPath("$.count").value(1));
        new Browser(mvc).get(URL).andExpect(status().isUnauthorized());
    }
}
