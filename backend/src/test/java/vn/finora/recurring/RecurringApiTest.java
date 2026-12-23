package vn.finora.recurring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static vn.finora.recurring.RecurringFixtures.URL;
import static vn.finora.recurring.RecurringFixtures.body;
import static vn.finora.recurring.RecurringFixtures.expense;
import static vn.finora.recurring.RecurringFixtures.id;
import static vn.finora.recurring.RecurringFixtures.setDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import vn.finora.recurring.service.RecurringScheduler;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.support.MoneyFixtures;
import vn.finora.support.MutableClock;
import vn.finora.support.TestClock;

/** Quản lý quy tắc. Hôm nay là thứ Hai 15/06/2026. */
@IntegrationTest
class RecurringApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    @Autowired
    private RecurringScheduler scheduler;

    private MoneyFixtures money;
    private RecurringFixtures recurring;
    private Browser browser;
    private long user;
    private long bank;
    private long cash;
    private long food;
    private long salary;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        money = new MoneyFixtures(jdbc);
        browser = Browser.registered(mvc);
        recurring = new RecurringFixtures(browser, jdbc);
        user = MoneyFixtures.userId(browser);
        bank = money.wallet(user, "BANK", 10_000_000);
        cash = money.wallet(user, "CASH", 0);
        food = money.category(user, "Ăn uống", "EXPENSE");
        salary = money.category(user, "Lương", "INCOME");
    }

    /** Bộ lập lịch xử lý quy tắc của mọi người dùng, nên phải dọn để không ảnh hưởng test khác. */
    @AfterEach
    void cleanUp() {
        clock.set(TestClock.START);
        money.assertReconciled(user);
        jdbc.update("DELETE FROM recurring_transactions");
    }

    private long monthly(String name, String start) throws Exception {
        return recurring.create(expense(name, 50_000, bank, food, "MONTHLY", "AUTO", start, null, 0));
    }

    @Test
    void createsReadsAndListsRules() throws Exception {
        long rent = id(browser.post(URL, expense(" Tiền ăn ", 50_000, bank, food, "MONTHLY", "CONFIRM", "2026-07-31", "2026-12-31", 0))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Tiền ăn")).andExpect(jsonPath("$.type").value("EXPENSE"))
                .andExpect(jsonPath("$.amount").value("50000.00")).andExpect(jsonPath("$.wallet.id").value(bank))
                .andExpect(jsonPath("$.wallet.status").value("ACTIVE")).andExpect(jsonPath("$.toWallet").value(nullValue()))
                .andExpect(jsonPath("$.category.name").value("Ăn uống")).andExpect(jsonPath("$.note").value("Ghi chú"))
                .andExpect(jsonPath("$.frequency").value("MONTHLY")).andExpect(jsonPath("$.mode").value("CONFIRM"))
                .andExpect(jsonPath("$.startDate").value("2026-07-31")).andExpect(jsonPath("$.endDate").value("2026-12-31"))
                .andExpect(jsonPath("$.nextRunDate").value("2026-07-31")).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.pendingCount").value(0)), "$.id");
        recurring.create(body("Lương", "INCOME", 9_000_000, bank, null, salary, "MONTHLY", "AUTO", "2026-07-05", null, 0));
        long transfer = recurring.create(body("Rút tiền mặt", "TRANSFER", 500_000, bank, cash, null, "WEEKLY", "AUTO", "2026-06-15", null, 0));
        recurring.get(transfer).andExpect(jsonPath("$.toWallet.id").value(cash)).andExpect(jsonPath("$.category").value(nullValue()));

        browser.get(URL).andExpect(jsonPath("$[*].name").value(contains("Rút tiền mặt", "Lương", "Tiền ăn")));
        recurring.act(rent, "pause").andExpect(status().isOk());
        browser.get(URL + "?status=PAUSED").andExpect(jsonPath("$[*].name").value(contains("Tiền ăn")));
        browser.get(URL + "?status=ENDED").andExpect(jsonPath("$.length()").value(0));
        // Chỉ tạo quy tắc thì chưa có giao dịch nào
        assertThat(money.balance(bank)).isEqualTo(10_000_000);
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
        "'', 1000, 2026-06-15, -, 400, VALIDATION_FAILED, name",
        "Ăn, 0, 2026-06-15, -, 400, VALIDATION_FAILED, amount",
        "Ăn, 1000, 2026-06-20, 2026-06-19, 400, VALIDATION_FAILED, endDate",
        "Ăn, 1000, 2026-06-14, -, 422, RECURRING_START_IN_PAST, startDate",
        "Ăn, 1000, +12026-06-14, -, 400, VALIDATION_FAILED, startDate",
    })
    void rejectsInvalidRules(String name, long amount, String start, String end, int status, String code, String field) throws Exception {
        browser.post(URL, expense(name, amount, bank, food, "DAILY", "AUTO", start, end, 0))
                .andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code)).andExpect(jsonPath("$.errors[0].field").value(field));
    }

    @Test
    void appliesTheSameRulesAsTransactions() throws Exception {
        browser.post(URL, body("Sai", "EXPENSE", 1000, bank, null, null, "DAILY", "AUTO", "2026-06-15", null, 0))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("categoryId"));
        browser.post(URL, body("Sai", "TRANSFER", 1000, bank, bank, null, "DAILY", "AUTO", "2026-06-15", null, 0))
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("TRANSFER_SAME_WALLET"));
        browser.post(URL, body("Sai", "INCOME", 1000, bank, null, food, "DAILY", "AUTO", "2026-06-15", null, 0))
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("CATEGORY_TYPE_MISMATCH"));
        browser.post(URL, body("Sai", "ADJUSTMENT", 1000, bank, null, null, "DAILY", "AUTO", "2026-06-15", null, 0))
                .andExpect(status().isBadRequest());
        money.archiveWallet(cash);
        browser.post(URL, expense("Sai", 1000, cash, food, "DAILY", "AUTO", "2026-06-15", null, 0))
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("WALLET_ARCHIVED"));
        browser.post("/api/v1/categories/" + food + "/archive", "{}").andExpect(status().isOk());
        browser.post(URL, expense("Sai", 1000, bank, food, "DAILY", "AUTO", "2026-06-15", null, 0))
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("CATEGORY_ARCHIVED"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM recurring_transactions WHERE user_id = ?", Long.class, user)).isZero();
    }

    @Test
    void changingTheScheduleMovesTheNextRunButNeverRepeatsAPeriod() throws Exception {
        long rule = monthly("Internet", "2026-06-15");
        scheduler.run();
        assertThat(recurring.nextRunDate(rule)).isEqualTo("2026-07-15");
        long old = recurring.version(rule);

        // Hôm nay đã ghi rồi, nên kỳ hằng ngày bắt đầu từ mai
        browser.put(URL + "/" + rule, expense("Internet", 70_000, bank, food, "DAILY", "AUTO", "2026-06-15", null, old))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nextRunDate").value("2026-06-16")).andExpect(jsonPath("$.amount").value("70000.00"));
        browser.put(URL + "/" + rule, expense("Internet", 70_000, bank, food, "DAILY", "AUTO", "2026-06-15", null, old))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));
        scheduler.run();
        assertThat(recurring.transactionDates(rule)).containsExactly("2026-06-15");
        assertThat(jdbc.queryForObject("SELECT amount FROM transactions WHERE recurring_transaction_id = ?", Long.class, rule)).isEqualTo(50_000);

        browser.put(URL + "/" + rule, expense("Internet", 70_000, bank, food, "DAILY", "AUTO", "2026-06-14", null, recurring.version(rule)))
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("RECURRING_START_IN_PAST"));
        browser.put(URL + "/" + rule, expense("Internet", 70_000, bank, food, "WEEKLY", "AUTO", "2026-08-01", null, recurring.version(rule)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nextRunDate").value("2026-08-01"));
    }

    @Test
    void renamingARuleKeepsPeriodsThatAreStillWaitingForTheScheduler() throws Exception {
        long rule = recurring.create(expense("Cà phê", 50_000, bank, food, "DAILY", "AUTO", "2026-06-15", null, 0));
        setDate(clock, "2026-06-17");
        browser.put(URL + "/" + rule, expense("Cà phê sáng", 50_000, bank, food, "DAILY", "AUTO", "2026-06-15", null, 0))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nextRunDate").value("2026-06-15"));
        scheduler.run();
        assertThat(recurring.transactionDates(rule)).containsExactly("2026-06-15", "2026-06-16", "2026-06-17");
    }

    @Test
    void endedRuleRunsAgainWhenTheEndDateIsMoved() throws Exception {
        long rule = recurring.create(expense("Khoá học", 50_000, bank, food, "WEEKLY", "AUTO", "2026-06-15", "2026-06-20", 0));
        scheduler.run();
        recurring.get(rule).andExpect(jsonPath("$.status").value("ENDED")).andExpect(jsonPath("$.nextRunDate").value(nullValue()));
        for (String action : new String[] {"pause", "resume", "skip-next"}) {
            recurring.act(rule, action).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("RECURRING_NOT_ACTIVE"));
        }
        browser.put(URL + "/" + rule, expense("Khoá học", 50_000, bank, food, "WEEKLY", "AUTO", "2026-06-15", "2026-07-31", recurring.version(rule)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE")).andExpect(jsonPath("$.nextRunDate").value("2026-06-22"));
        browser.put(URL + "/" + rule, expense("Khoá học", 50_000, bank, food, "WEEKLY", "AUTO", "2026-06-15", "2026-06-16", recurring.version(rule)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ENDED"));
    }

    @Test
    void skipsTheNextPeriod() throws Exception {
        long rule = monthly("Internet", "2026-06-15");
        recurring.act(rule, "skip-next").andExpect(status().isOk()).andExpect(jsonPath("$.nextRunDate").value("2026-07-15"));
        recurring.act(rule, "skip-next").andExpect(status().isOk()).andExpect(jsonPath("$.nextRunDate").value("2026-08-15"));
        // Tạm dừng rồi tiếp tục không làm kỳ đã bỏ qua quay lại
        recurring.act(rule, "pause").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAUSED"));
        recurring.act(rule, "pause").andExpect(status().isConflict());
        recurring.act(rule, "resume").andExpect(status().isOk()).andExpect(jsonPath("$.nextRunDate").value("2026-08-15"));
        setDate(clock, "2026-08-15");
        scheduler.run();
        assertThat(recurring.history(rule)).containsExactly("2026-06-15 SKIPPED", "2026-07-15 SKIPPED", "2026-08-15 COMPLETED");
    }

    @Test
    void deletingARuleKeepsItsTransactions() throws Exception {
        long rule = monthly("Internet", "2026-06-15");
        scheduler.run();
        long transaction = id(recurring.executions(rule), "$.items[0].transactionId");
        browser.delete(URL + "/" + rule).andExpect(status().isNoContent());
        browser.get(URL + "/" + rule).andExpect(status().isNotFound());
        browser.get(URL + "/" + rule + "/executions").andExpect(status().isNotFound());
        browser.get("/api/v1/transactions/" + transaction).andExpect(status().isOk())
                .andExpect(jsonPath("$.recurringTransactionId").value(nullValue()));
        assertThat(money.balance(bank)).isEqualTo(9_950_000);
    }

    /** PRD A35. */
    @Test
    void walletAndCategoryInUseCannotBeDeleted() throws Exception {
        long rule = recurring.create(body("Rút tiền mặt", "TRANSFER", 500_000, bank, cash, null, "WEEKLY", "AUTO", "2026-06-20", null, 0));
        browser.delete("/api/v1/wallets/" + cash).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("WALLET_IN_USE_BY_RECURRING"));
        long other = monthly("Ăn trưa", "2026-06-20");
        browser.delete("/api/v1/categories/" + food).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CATEGORY_IN_USE"));
        browser.delete(URL + "/" + rule).andExpect(status().isNoContent());
        browser.delete(URL + "/" + other).andExpect(status().isNoContent());
        browser.delete("/api/v1/wallets/" + cash).andExpect(status().isNoContent());
        browser.delete("/api/v1/categories/" + food).andExpect(status().isNoContent());
    }

    /** T-AUTH-5. */
    @Test
    void otherUsersCannotSeeOrUseARule() throws Exception {
        long rule = recurring.create(expense("Riêng tư", 50_000, bank, food, "MONTHLY", "CONFIRM", "2026-06-15", null, 0));
        scheduler.run();
        long execution = recurring.latestExecution(rule);
        Browser stranger = Browser.registered(mvc);
        String own = URL + "/" + rule;
        stranger.get(URL).andExpect(jsonPath("$.length()").value(0));
        stranger.get(own).andExpect(status().isNotFound());
        stranger.get(own + "/executions").andExpect(status().isNotFound());
        stranger.put(own, expense("Chiếm", 1, bank, food, "DAILY", "AUTO", "2026-06-15", null, 1)).andExpect(status().isNotFound());
        stranger.delete(own).andExpect(status().isNotFound());
        for (String action : new String[] {"pause", "resume", "skip-next", "executions/" + execution + "/confirm", "executions/" + execution + "/skip"}) {
            stranger.post(own + "/" + action, "{}").andExpect(status().isNotFound());
        }
        stranger.post(URL, expense("Ví người khác", 1, bank, food, "DAILY", "AUTO", "2026-06-15", null, 0))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.errors[0].field").value("walletId"));

        // Kỳ của quy tắc này không dùng được qua quy tắc khác, dù cùng người dùng
        long other = monthly("Khác", "2026-06-20");
        browser.post(URL + "/" + other + "/executions/" + execution + "/confirm", "{}").andExpect(status().isNotFound());
        recurring.get(rule).andExpect(jsonPath("$.pendingCount").value(1)).andExpect(jsonPath("$.name").value("Riêng tư"));
    }
}
