package vn.finora.savings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.support.MoneyFixtures;
import vn.finora.support.MutableClock;
import vn.finora.support.TestClock;

/** Hôm nay là thứ Hai 15/06/2026. */
@IntegrationTest
class SavingsGoalApiTest {

    private static final String URL = "/api/v1/savings-goals";
    private static final String TRANSACTIONS = "/api/v1/transactions";
    private static final long MILLION = 1_000_000;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private MoneyFixtures money;
    private Browser browser;
    private long user;
    private long bank;
    private long cash;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        money = new MoneyFixtures(jdbc);
        browser = Browser.registered(mvc);
        user = MoneyFixtures.userId(browser);
        bank = money.wallet(user, "BANK", 50 * MILLION);
        cash = money.wallet(user, "CASH", 0);
    }

    /** Mọi test, kể cả test bị từ chối giữa chừng, phải để sổ cái và lịch sử góp khớp với giao dịch. */
    @AfterEach
    void everythingAgrees() {
        clock.set(TestClock.START);
        money.assertReconciled(user);
        assertThat(jdbc.queryForList("""
                SELECT t.id FROM transactions t
                JOIN savings_goals g ON g.user_id = t.user_id AND g.wallet_id IN (t.wallet_id, t.to_wallet_id)
                LEFT JOIN goal_contributions c ON c.transaction_id = t.id AND c.goal_id = g.id
                WHERE t.user_id = ? AND t.type = 'TRANSFER'
                  AND (c.id IS NULL OR c.amount <> t.amount OR c.contribution_date <> t.transaction_date
                       OR (c.deleted_at IS NULL) <> (t.deleted_at IS NULL)
                       OR c.direction <> CASE WHEN t.to_wallet_id = g.wallet_id THEN 'DEPOSIT' ELSE 'WITHDRAWAL' END)""", user)).isEmpty();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM goal_contributions c JOIN transactions t ON t.id = c.transaction_id JOIN savings_goals g ON g.id = c.goal_id
                WHERE c.user_id = ? AND (t.type <> 'TRANSFER' OR g.wallet_id NOT IN (t.wallet_id, t.to_wallet_id))""", Long.class, user)).isZero();
    }

    private static <T> T read(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
    }

    private static long id(ResultActions result, String path) throws Exception {
        return ((Number) read(result, path)).longValue();
    }

    private static String goalBody(String name, long target, String start, String end, Long wallet) {
        return """
                {"name": "%s", "targetAmount": "%d", "startDate": "%s", "targetDate": %s, "walletId": %s}"""
                .formatted(name, target, start, end == null ? null : '"' + end + '"', wallet);
    }

    private long goal(String name, long target) throws Exception {
        return id(browser.post(URL, goalBody(name, target, "2026-06-01", null, null)).andExpect(status().isCreated()), "$.id");
    }

    private ResultActions get(long goal) throws Exception {
        return browser.get(URL + "/" + goal).andExpect(status().isOk());
    }

    private long walletOf(long goal) throws Exception {
        return id(get(goal), "$.wallet.id");
    }

    private String statusOf(long goal) throws Exception {
        return read(get(goal), "$.status");
    }

    private ResultActions update(long goal, long target, String status) throws Exception {
        long version = id(get(goal), "$.version");
        return browser.put(URL + "/" + goal, """
                {"name": "Đổi tên", "targetAmount": "%d", "startDate": "2026-06-01", "status": %s, "version": %d}"""
                .formatted(target, status == null ? null : '"' + status + '"', version));
    }

    private ResultActions deposit(long goal, UUID request, long source, long amount) throws Exception {
        return browser.post(URL + "/" + goal + "/contributions", """
                {"clientRequestId": "%s", "sourceWalletId": %d, "amount": "%d", "contributionDate": "2026-06-10", "note": "Lương"}"""
                .formatted(request, source, amount));
    }

    /** @return id giao dịch */
    private long deposit(long goal, long amount) throws Exception {
        return id(deposit(goal, UUID.randomUUID(), bank, amount).andExpect(status().isCreated()), "$.transaction.id");
    }

    private ResultActions withdraw(long goal, long destination, long amount) throws Exception {
        return browser.post(URL + "/" + goal + "/withdrawals", """
                {"clientRequestId": "%s", "destinationWalletId": %d, "amount": "%d", "contributionDate": "2026-06-12"}"""
                .formatted(UUID.randomUUID(), destination, amount));
    }

    private static String transaction(String type, long wallet, Long to, Long category, long amount, long version) {
        return """
                {"clientRequestId": "%s", "type": "%s", "walletId": %d, "toWalletId": %s, "categoryId": %s, "amount": "%d",
                 "transactionDate": "2026-06-14", "version": %d}""".formatted(UUID.randomUUID(), type, wallet, to, category, amount, version);
    }

    private ResultActions edit(long transaction, String type, long wallet, Long to, Long category, long amount) throws Exception {
        long version = id(browser.get(TRANSACTIONS + "/" + transaction), "$.version");
        return browser.put(TRANSACTIONS + "/" + transaction, transaction(type, wallet, to, category, amount, version));
    }

    private ResultActions contributions(long goal) throws Exception {
        return browser.get(URL + "/" + goal + "/contributions").andExpect(status().isOk());
    }

    @Test
    void createsAGoalWithItsOwnSavingsWallet() throws Exception {
        ResultActions created = browser.post(URL, """
                {"name": " Du lịch ", "targetAmount": "3000000", "startDate": "2026-06-01", "targetDate": "2027-01-01", "newWalletName": "Quỹ đi chơi"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Du lịch")).andExpect(jsonPath("$.currentAmount").value("0.00"))
                .andExpect(jsonPath("$.remainingAmount").value("3000000.00")).andExpect(jsonPath("$.progressPercent").value("0.00"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS")).andExpect(jsonPath("$.completedAt").value(nullValue()))
                .andExpect(jsonPath("$.wallet.name").value("Quỹ đi chơi")).andExpect(jsonPath("$.wallet.status").value("ACTIVE"));
        browser.get("/api/v1/wallets/" + id(created, "$.wallet.id"))
                .andExpect(jsonPath("$.type").value("SAVINGS")).andExpect(jsonPath("$.linkedGoalId").value(id(created, "$.id")));

        long other = goal("Laptop", 10 * MILLION);
        get(other).andExpect(jsonPath("$.wallet.name").value("Laptop"));
        browser.get(URL).andExpect(jsonPath("$[*].name").value(contains("Du lịch", "Laptop")));
        browser.post(URL + "/" + other + "/complete", null).andExpect(status().isOk());
        browser.get(URL + "?status=COMPLETED").andExpect(jsonPath("$[*].name").value(contains("Laptop")));
        browser.get(URL + "?status=CANCELLED&status=IN_PROGRESS").andExpect(jsonPath("$[*].name").value(contains("Du lịch")));
        browser.get("/api/v1/wallets").andExpect(jsonPath("$.items[?(@.linkedGoalId == " + other + ")]").value(hasSize(1)));
    }

    @Test
    void usesAnExistingSavingsWallet() throws Exception {
        long savings = money.wallet(user, "SAVINGS", 2 * MILLION);
        browser.post(URL, goalBody("Quỹ", 3 * MILLION, "2026-06-01", null, savings)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentAmount").value("2000000.00"))
                // Còn thiếu tiền thì không được làm tròn lên
                .andExpect(jsonPath("$.progressPercent").value("66.66")).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        browser.post(URL, goalBody("Trùng", MILLION, "2026-06-01", null, savings)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SAVINGS_WALLET_ALREADY_LINKED")).andExpect(jsonPath("$.errors[0].field").value("walletId"));

        browser.post(URL, goalBody("Sai loại", MILLION, "2026-06-01", null, bank))
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("WALLET_NOT_SAVINGS"));
        long archived = money.wallet(user, "SAVINGS", 0);
        money.archiveWallet(archived);
        browser.post(URL, goalBody("Lưu trữ", MILLION, "2026-06-01", null, archived))
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("WALLET_ARCHIVED"));

        long full = money.wallet(user, "SAVINGS", 5 * MILLION);
        browser.post(URL, goalBody("Đã đủ", 5 * MILLION, "2026-06-01", null, full)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED")).andExpect(jsonPath("$.completedAt").value(notNullValue()));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
        "'', 1000, 2026-06-01, -, name",
        "Quỹ, 0, 2026-06-01, -, targetAmount",
        "Quỹ, 1000, 2026-06-01, 2026-05-31, targetDate",
    })
    void rejectsInvalidGoals(String name, long target, String start, String end, String field) throws Exception {
        browser.post(URL, goalBody(name, target, start, end, null)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value(field));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM wallets WHERE user_id = ? AND type = 'SAVINGS'", Long.class, user)).isZero();
    }

    /** T-SAV-1. */
    @Test
    void depositIsATransferNotAnExpense() throws Exception {
        long goal = goal("Du lịch", 10 * MILLION);
        deposit(goal, UUID.randomUUID(), bank, 4 * MILLION).andExpect(status().isCreated())
                .andExpect(jsonPath("$.contribution.direction").value("DEPOSIT")).andExpect(jsonPath("$.contribution.amount").value("4000000.00"))
                .andExpect(jsonPath("$.contribution.counterpartWallet.id").value(bank)).andExpect(jsonPath("$.contribution.note").value("Lương"))
                .andExpect(jsonPath("$.transaction.type").value("TRANSFER")).andExpect(jsonPath("$.transaction.title").value("Góp tiết kiệm: Du lịch"))
                .andExpect(jsonPath("$.transaction.goalLinks[0].goalId").value(goal))
                .andExpect(jsonPath("$.transaction.goalLinks[0].goalName").value("Du lịch"))
                .andExpect(jsonPath("$.transaction.goalLinks[0].direction").value("DEPOSIT"))
                .andExpect(jsonPath("$.goal.currentAmount").value("4000000.00")).andExpect(jsonPath("$.goal.progressPercent").value("40.00"));
        withdraw(goal, cash, MILLION).andExpect(status().isCreated())
                .andExpect(jsonPath("$.contribution.direction").value("WITHDRAWAL")).andExpect(jsonPath("$.contribution.counterpartWallet.id").value(cash))
                .andExpect(jsonPath("$.transaction.title").value("Rút tiết kiệm: Du lịch"))
                .andExpect(jsonPath("$.goal.remainingAmount").value("7000000.00"));

        assertThat(money.balance(bank)).isEqualTo(46 * MILLION);
        assertThat(money.balance(cash)).isEqualTo(MILLION);
        browser.get("/api/v1/reports/overview?from=2026-06-01&to=2026-06-30").andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBalance").value("50000000.00"))
                .andExpect(jsonPath("$.totalIncome").value("0.00")).andExpect(jsonPath("$.totalExpense").value("0.00"));
        browser.get(TRANSACTIONS + "?type=TRANSFER").andExpect(jsonPath("$.items[*].goalLinks[0].direction").value(contains("WITHDRAWAL", "DEPOSIT")));
        contributions(goal).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[*].direction").value(contains("WITHDRAWAL", "DEPOSIT")));
        browser.get(URL + "/" + goal + "/contributions?sort=contributionDate,asc&size=1").andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items[*].direction").value(contains("DEPOSIT")));
        browser.get(URL + "/" + goal + "/contributions?sort=amount").andExpect(status().isBadRequest());
    }

    /** T-SAV-2. */
    @Test
    void repeatedDepositIsRecordedOnce() throws Exception {
        long goal = goal("Du lịch", 10 * MILLION);
        UUID request = UUID.randomUUID();
        long first = id(deposit(goal, request, bank, MILLION).andExpect(status().isCreated()), "$.contribution.id");
        update(goal, 10 * MILLION, "CANCELLED").andExpect(status().isOk());
        deposit(goal, request, bank, MILLION).andExpect(status().isOk()).andExpect(header().string("Idempotent-Replay", "true"))
                .andExpect(jsonPath("$.contribution.id").value(first)).andExpect(jsonPath("$.goal.currentAmount").value("1000000.00"));
        assertThat(money.balance(bank)).isEqualTo(49 * MILLION);
        contributions(goal).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void rejectsUnusableContributions() throws Exception {
        long goal = goal("Du lịch", 10 * MILLION);
        deposit(goal, UUID.randomUUID(), walletOf(goal), MILLION).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("CONTRIBUTION_WALLET_INVALID")).andExpect(jsonPath("$.errors[0].field").value("sourceWalletId"));
        deposit(goal, UUID.randomUUID(), bank, 0).andExpect(status().isBadRequest());
        deposit(goal, UUID.randomUUID(), 0, MILLION).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].field").value("sourceWalletId"));
        browser.post(URL + "/" + goal + "/withdrawals", """
                {"clientRequestId": "%s", "destinationWalletId": %d, "amount": "1000", "contributionDate": "2026-06-16"}"""
                .formatted(UUID.randomUUID(), cash)).andExpect(jsonPath("$.code").value("TRANSACTION_DATE_IN_FUTURE"))
                .andExpect(jsonPath("$.errors[0].field").value("contributionDate"));
        money.archiveWallet(cash);
        withdraw(goal, cash, MILLION).andExpect(jsonPath("$.code").value("WALLET_ARCHIVED"))
                .andExpect(jsonPath("$.errors[0].field").value("destinationWalletId"));
        money.archiveWallet(walletOf(goal));
        deposit(goal, UUID.randomUUID(), bank, MILLION).andExpect(jsonPath("$.code").value("WALLET_ARCHIVED"))
                .andExpect(jsonPath("$.errors").value(empty()));
        update(goal, 10 * MILLION, "CANCELLED").andExpect(status().isOk());
        deposit(goal, UUID.randomUUID(), bank, MILLION).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("GOAL_CANCELLED"));
        assertThat(money.balance(bank)).isEqualTo(50 * MILLION);
    }

    /** T-SAV-3. */
    @Test
    void savingsWalletNeverGoesNegative() throws Exception {
        long goal = goal("Du lịch", 10 * MILLION);
        long savings = walletOf(goal);
        long food = money.category(user, "Ăn uống", "EXPENSE");
        long deposited = deposit(goal, 3 * MILLION);
        long withdrawn = id(withdraw(goal, cash, 2 * MILLION).andExpect(status().isCreated()), "$.transaction.id");
        // Trong ví còn 1 triệu
        rejectedAsNegative(withdraw(goal, cash, MILLION + 1));
        rejectedAsNegative(browser.post(TRANSACTIONS, transaction("TRANSFER", savings, cash, null, MILLION + 1, 0)));
        rejectedAsNegative(browser.post(TRANSACTIONS, transaction("EXPENSE", savings, null, food, MILLION + 1, 0)));
        rejectedAsNegative(browser.post("/api/v1/wallets/" + savings + "/adjustments", """
                {"clientRequestId": "%s", "actualBalance": "-1"}""".formatted(UUID.randomUUID())));
        rejectedAsNegative(edit(deposited, "TRANSFER", bank, savings, null, 2 * MILLION - 1));
        rejectedAsNegative(browser.delete(TRANSACTIONS + "/" + deposited));

        browser.delete(TRANSACTIONS + "/" + withdrawn).andExpect(status().isOk());
        withdraw(goal, cash, 3 * MILLION).andExpect(status().isCreated());
        rejectedAsNegative(browser.post(TRANSACTIONS + "/" + withdrawn + "/restore", null));
        assertThat(money.balance(savings)).isZero();
    }

    private static void rejectedAsNegative(ResultActions result) throws Exception {
        result.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("SAVINGS_BALANCE_NEGATIVE"));
    }

    /** T-SAV-4. Mỗi bước còn được {@link #everythingAgrees} đối chiếu ở cuối test. */
    @Test
    void contributionFollowsItsTransaction() throws Exception {
        long goal = goal("Du lịch", 10 * MILLION);
        long savings = walletOf(goal);
        long id = deposit(goal, 3 * MILLION);

        edit(id, "TRANSFER", bank, savings, null, 5 * MILLION).andExpect(status().isOk());
        contributions(goal).andExpect(jsonPath("$.items[0].amount").value("5000000.00"))
                .andExpect(jsonPath("$.items[0].contributionDate").value("2026-06-14"));
        get(goal).andExpect(jsonPath("$.progressPercent").value("50.00"));

        browser.delete(TRANSACTIONS + "/" + id).andExpect(status().isOk());
        contributions(goal).andExpect(jsonPath("$.items").value(empty()));
        get(goal).andExpect(jsonPath("$.currentAmount").value("0.00"));
        browser.post(TRANSACTIONS + "/" + id + "/restore", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.goalLinks[0].goalId").value(goal));
        contributions(goal).andExpect(jsonPath("$.items").value(hasSize(1)));

        edit(id, "TRANSFER", bank, cash, null, 5 * MILLION).andExpect(status().isOk()).andExpect(jsonPath("$.goalLinks").value(empty()));
        contributions(goal).andExpect(jsonPath("$.items").value(empty()));
        edit(id, "TRANSFER", bank, savings, null, 5 * MILLION).andExpect(status().isOk());
        contributions(goal).andExpect(jsonPath("$.items").value(hasSize(1)));
        edit(id, "INCOME", savings, null, money.category(user, "Lương", "INCOME"), 5 * MILLION).andExpect(status().isOk());
        contributions(goal).andExpect(jsonPath("$.items").value(empty()));
        get(goal).andExpect(jsonPath("$.currentAmount").value("5000000.00"));

        // Đổi chiều một lần chuyển: góp thành rút
        long moved = id(browser.post(TRANSACTIONS, transaction("TRANSFER", bank, savings, null, MILLION, 0)).andExpect(status().isCreated()), "$.id");
        edit(moved, "TRANSFER", savings, bank, null, MILLION).andExpect(status().isOk());
        contributions(goal).andExpect(jsonPath("$.items[*].direction").value(contains("WITHDRAWAL")));
    }

    @Test
    void transferBetweenTwoGoalsCountsForBoth() throws Exception {
        long from = goal("Laptop", 10 * MILLION);
        long to = goal("Du lịch", 10 * MILLION);
        deposit(from, 3 * MILLION);
        deposit(to, UUID.randomUUID(), walletOf(from), 2 * MILLION).andExpect(status().isCreated())
                .andExpect(jsonPath("$.contribution.direction").value("DEPOSIT")).andExpect(jsonPath("$.transaction.goalLinks").value(hasSize(2)));
        contributions(from).andExpect(jsonPath("$.items[*].direction").value(containsInAnyOrder("WITHDRAWAL", "DEPOSIT")));
        contributions(to).andExpect(jsonPath("$.items[*].direction").value(contains("DEPOSIT")));
        rejectedAsNegative(deposit(to, UUID.randomUUID(), walletOf(from), 2 * MILLION));
    }

    /** T-SAV-5 (trừ phần thông báo, làm ở G6-7). */
    @Test
    void completesWhenReachedAndStaysCompletedAfterWithdrawing() throws Exception {
        long goal = goal("Du lịch", 3 * MILLION);
        deposit(goal, 2 * MILLION);
        assertThat(statusOf(goal)).isEqualTo("IN_PROGRESS");
        deposit(goal, MILLION);
        get(goal).andExpect(jsonPath("$.status").value("COMPLETED")).andExpect(jsonPath("$.completedAt").value(notNullValue()));

        withdraw(goal, cash, 2 * MILLION).andExpect(status().isCreated()).andExpect(jsonPath("$.goal.status").value("COMPLETED"));
        update(goal, 3 * MILLION, null).andExpect(jsonPath("$.status").value("COMPLETED")).andExpect(jsonPath("$.name").value("Đổi tên"));
        update(goal, 4 * MILLION, null).andExpect(jsonPath("$.status").value("IN_PROGRESS")).andExpect(jsonPath("$.completedAt").value(nullValue()));
        update(goal, MILLION, null).andExpect(jsonPath("$.status").value("COMPLETED"));

        // Mở lại khi đã đủ tiền: góp thêm không tự hoàn thành lần nữa, vì số dư không vượt qua mức mục tiêu
        update(goal, MILLION, "IN_PROGRESS").andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        deposit(goal, MILLION);
        assertThat(statusOf(goal)).isEqualTo("IN_PROGRESS");
    }

    @Test
    void anyIncreaseCanCompleteAGoal() throws Exception {
        long interest = goal("Tiền lãi", MILLION);
        browser.post("/api/v1/wallets/" + walletOf(interest) + "/adjustments", """
                {"clientRequestId": "%s", "actualBalance": "1000000"}""".formatted(UUID.randomUUID())).andExpect(status().isCreated());
        assertThat(statusOf(interest)).isEqualTo("COMPLETED");
        contributions(interest).andExpect(jsonPath("$.items").value(empty()));

        // Xoá một lần rút cũng làm số dư tăng
        long goal = goal("Laptop", 2 * MILLION);
        deposit(goal, MILLION);
        long withdrawn = id(withdraw(goal, cash, MILLION), "$.transaction.id");
        deposit(goal, MILLION);
        assertThat(statusOf(goal)).isEqualTo("IN_PROGRESS");
        browser.delete(TRANSACTIONS + "/" + withdrawn).andExpect(status().isOk());
        assertThat(statusOf(goal)).isEqualTo("COMPLETED");
    }

    @Test
    void changesStatusByHand() throws Exception {
        long goal = goal("Du lịch", 3 * MILLION);
        browser.post(URL + "/" + goal + "/complete", null).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
        update(goal, 3 * MILLION, "COMPLETED").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("status"));
        update(goal, 3 * MILLION, "CANCELLED").andExpect(jsonPath("$.status").value("CANCELLED")).andExpect(jsonPath("$.completedAt").value(nullValue()));
        browser.post(URL + "/" + goal + "/complete", null).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("GOAL_CANCELLED"));

        // Mục tiêu đã huỷ không tự hoàn thành, nhưng chuyển tiền vào ví vẫn được ghi nhận là góp
        browser.post(TRANSACTIONS, transaction("TRANSFER", bank, walletOf(goal), null, 3 * MILLION, 0)).andExpect(status().isCreated());
        assertThat(statusOf(goal)).isEqualTo("CANCELLED");
        contributions(goal).andExpect(jsonPath("$.items").value(hasSize(1)));
        update(goal, 3 * MILLION, "IN_PROGRESS").andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        browser.put(URL + "/" + goal, """
                {"name": "Cũ", "targetAmount": "1000", "startDate": "2026-06-01", "version": 0}""")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));
    }

    @Test
    void linkedWalletIsProtectedUntilTheGoalIsDeleted() throws Exception {
        long goal = goal("Du lịch", 3 * MILLION);
        long savings = walletOf(goal);
        String asBank = """
                {"name": "Ví", "type": "BANK", "initialBalance": "0", "version": %d}""";
        browser.put("/api/v1/wallets/" + savings, asBank.formatted(id(browser.get("/api/v1/wallets/" + savings), "$.version")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("WALLET_TYPE_CHANGE_NOT_ALLOWED"));
        browser.delete("/api/v1/wallets/" + savings).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("WALLET_LINKED_TO_GOAL"));

        long id = deposit(goal, MILLION);
        browser.delete("/api/v1/wallets/" + savings).andExpect(jsonPath("$.code").value("WALLET_HAS_TRANSACTIONS"));
        browser.delete(URL + "/" + goal).andExpect(status().isNoContent());
        browser.get(URL + "/" + goal).andExpect(status().isNotFound());
        assertThat(money.balance(savings)).isEqualTo(MILLION);
        browser.get("/api/v1/wallets/" + savings).andExpect(jsonPath("$.linkedGoalId").value(nullValue()));
        browser.get(TRANSACTIONS + "/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.goalLinks").value(empty()));

        // Hết gắn mục tiêu thì sửa, xoá giao dịch và xoá ví như bình thường
        browser.delete(TRANSACTIONS + "/" + id).andExpect(status().isOk());
        browser.delete("/api/v1/wallets/" + savings).andExpect(status().isNoContent());
    }

    @Test
    void longGoalNameStillFitsTheTransactionTitle() throws Exception {
        long goal = goal("x".repeat(100), 3 * MILLION);
        deposit(goal, UUID.randomUUID(), bank, MILLION).andExpect(status().isCreated())
                .andExpect(jsonPath("$.transaction.title").value(endsWith("x…")));
    }

    /** T-AUTH-5. */
    @Test
    void cannotTouchAnotherUsersGoal() throws Exception {
        long goal = goal("Du lịch", 3 * MILLION);
        deposit(goal, MILLION);
        long savings = money.wallet(user, "SAVINGS", 0);
        Browser stranger = Browser.registered(mvc);
        long strangerWallet = money.wallet(MoneyFixtures.userId(stranger), "BANK", MILLION);
        String path = URL + "/" + goal;

        stranger.get(URL).andExpect(jsonPath("$").value(empty()));
        stranger.get(path).andExpect(status().isNotFound());
        stranger.get(path + "/contributions").andExpect(status().isNotFound());
        stranger.put(path, """
                {"name": "Hack", "targetAmount": "1000", "startDate": "2026-06-01", "version": 0}""").andExpect(status().isNotFound());
        stranger.delete(path).andExpect(status().isNotFound());
        stranger.post(path + "/complete", null).andExpect(status().isNotFound());
        stranger.post(path + "/contributions", """
                {"clientRequestId": "%s", "sourceWalletId": %d, "amount": "1000", "contributionDate": "2026-06-10"}"""
                .formatted(UUID.randomUUID(), strangerWallet)).andExpect(status().isNotFound());
        stranger.post(path + "/withdrawals", """
                {"clientRequestId": "%s", "destinationWalletId": %d, "amount": "1000", "contributionDate": "2026-06-10"}"""
                .formatted(UUID.randomUUID(), strangerWallet)).andExpect(status().isNotFound());
        stranger.post(URL, goalBody("Mượn ví", 1000, "2026-06-01", null, savings)).andExpect(status().isNotFound());
        // Rút tiền của mình sang ví người khác cũng không được
        withdraw(goal, strangerWallet, 1000).andExpect(status().isNotFound());
        get(goal).andExpect(jsonPath("$.name").value("Du lịch")).andExpect(jsonPath("$.currentAmount").value("1000000.00"));
    }
}
