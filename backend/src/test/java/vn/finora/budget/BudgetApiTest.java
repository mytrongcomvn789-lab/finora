package vn.finora.budget;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.util.List;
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
class BudgetApiTest {

    private static final String URL = "/api/v1/budgets";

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
    private long food;
    private long shopping;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        money = new MoneyFixtures(jdbc);
        browser = Browser.registered(mvc);
        user = MoneyFixtures.userId(browser);
        bank = money.wallet(user, "BANK", 50_000_000);
        cash = money.wallet(user, "CASH", 0);
        food = money.category(user, "Ăn uống", "EXPENSE");
        shopping = money.category(user, "Mua sắm", "EXPENSE");
    }

    @AfterEach
    void restoreClock() {
        clock.set(TestClock.START);
    }

    private static String body(String name, Long category, String amount, String period, String start, String end) {
        return """
                {"version": 0, "name": "%s", "categoryId": %s, "amount": "%s", "period": "%s", "startDate": "%s", "endDate": %s}"""
                .formatted(name, category, amount, period, start, end == null ? null : '"' + end + '"');
    }

    private static long id(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private long create(Long category, String amount, String period, String start, String end) throws Exception {
        return id(browser.post(URL, body(period + " " + category, category, amount, period, start, end)).andExpect(status().isCreated()));
    }

    private long record(String type, long wallet, Long to, Long category, long amount, String date) throws Exception {
        return id(browser.post("/api/v1/transactions", """
                {"clientRequestId": "%s", "type": "%s", "walletId": %d, "toWalletId": %s, "categoryId": %s, "amount": "%d", "transactionDate": "%s"}"""
                .formatted(UUID.randomUUID(), type, wallet, to, category, amount, date)).andExpect(status().isCreated()));
    }

    private void spend(long category, long amount, String date) throws Exception {
        record("EXPENSE", bank, null, category, amount, date);
    }

    private static void expectError(ResultActions result, int status, String code, String field) throws Exception {
        result.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
        if (field != null) {
            result.andExpect(jsonPath("$.errors[0].field").value(field));
        }
    }

    /** T-BUD-1 */
    @Test
    void countsOnlyExpensesOfTheCategoryInThePeriodAcrossWallets() throws Exception {
        long id = create(food, "4000000", "MONTHLY", "2026-01-01", null);
        spend(food, 3_000_000, "2026-06-01");
        record("EXPENSE", cash, null, food, 400_000, "2026-06-15");
        spend(food, 9_000_000, "2026-05-31"); // kỳ trước
        spend(shopping, 5_000_000, "2026-06-10");
        record("TRANSFER", bank, cash, null, 1_000_000, "2026-06-10");
        record("INCOME", bank, null, money.category(user, "Lương", "INCOME"), 7_000_000, "2026-06-10");
        money.adjust(user, bank, -2_000_000);
        browser.delete("/api/v1/transactions/" + record("EXPENSE", bank, null, food, 777_000, "2026-06-12")).andExpect(status().isOk());

        browser.get(URL).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].category.name").value("Ăn uống"))
                .andExpect(jsonPath("$[0].amount").value("4000000.00"))
                .andExpect(jsonPath("$[0].isActive").value(true))
                .andExpect(jsonPath("$[0].currentPeriod.periodStart").value("2026-06-01"))
                .andExpect(jsonPath("$[0].currentPeriod.periodEnd").value("2026-06-30"))
                .andExpect(jsonPath("$[0].currentPeriod.spent").value("3400000.00"))
                .andExpect(jsonPath("$[0].currentPeriod.remaining").value("600000.00"))
                .andExpect(jsonPath("$[0].currentPeriod.usagePercent").value("85.00"))
                .andExpect(jsonPath("$[0].currentPeriod.level").value("NEAR_LIMIT"))
                .andExpect(jsonPath("$[0].history").doesNotExist());
        browser.get(URL + "?date=2026-05-20").andExpect(jsonPath("$[0].currentPeriod.spent").value("9000000.00"))
                .andExpect(jsonPath("$[0].currentPeriod.remaining").value("-5000000.00"))
                .andExpect(jsonPath("$[0].currentPeriod.level").value("EXCEEDED"));
        browser.get(URL + "?date=2025-12-31").andExpect(jsonPath("$[0].isActive").value(false))
                .andExpect(jsonPath("$[0].currentPeriod").value(nullValue()));
    }

    @Test
    void overlappingBudgetsAreEachCountedOnTheirOwn() throws Exception {
        create(food, "1000000", "WEEKLY", "2026-01-01", null);
        create(food, "9000000", "YEARLY", "2026-01-01", null);
        create(null, "3000000", "MONTHLY", "2026-06-10", null); // kỳ đầu bị cắt từ 10/06
        create(shopping, "500000", "CUSTOM", "2026-06-05", "2026-06-20");
        create(shopping, "500000", "CUSTOM", "2026-07-05", "2026-07-20"); // chưa bắt đầu
        spend(food, 100_000, "2026-06-15"); // tuần này
        spend(food, 20_000, "2026-06-14"); // tuần trước
        spend(food, 3_000, "2026-02-01");
        spend(shopping, 400_000, "2026-06-05");

        String json = browser.get(URL).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        // Ngân sách tổng đứng đầu, còn lại theo tên
        assertThat(JsonPath.<List<String>>read(json, "$[*].period")).containsExactly("MONTHLY", "CUSTOM", "CUSTOM", "WEEKLY", "YEARLY");
        assertThat(JsonPath.<List<String>>read(json, "$[*].currentPeriod.spent")).containsExactly("120000.00", "400000.00", "100000.00", "123000.00");
        assertThat(JsonPath.<Object>read(json, "$[0].category")).isNull();
        assertThat(JsonPath.<String>read(json, "$[0].currentPeriod.periodStart")).isEqualTo("2026-06-10");

        browser.get("/api/v1/reports/overview?range=LAST_MONTH").andExpect(status().isOk())
                .andExpect(jsonPath("$.budgets.length()").value(4)) // không gồm ngân sách chưa bắt đầu, không theo bộ lọc
                .andExpect(jsonPath("$.budgets[0].usagePercent").value("80.00"))
                .andExpect(jsonPath("$.budgets[0].level").value("NEAR_LIMIT"))
                .andExpect(jsonPath("$.budgets[1].spent").value("100000.00"))
                .andExpect(jsonPath("$.budgets[1].amount").value("1000000.00"))
                .andExpect(jsonPath("$.budgets[3].usagePercent").value("1.37"));
    }

    @Test
    void detailShowsEarlierPeriodsNewestFirst() throws Exception {
        long id = create(food, "1000000", "MONTHLY", "2026-04-10", null);
        spend(food, 50_000, "2026-06-02");
        spend(food, 1_200_000, "2026-05-31");
        spend(food, 7_000, "2026-04-10");
        spend(food, 9_000, "2026-04-09"); // trước ngày bắt đầu
        browser.get(URL + "/" + id).andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPeriod.spent").value("50000.00"))
                .andExpect(jsonPath("$.history.length()").value(2))
                .andExpect(jsonPath("$.history[0].periodStart").value("2026-05-01"))
                .andExpect(jsonPath("$.history[0].spent").value("1200000.00"))
                .andExpect(jsonPath("$.history[0].level").value("EXCEEDED"))
                .andExpect(jsonPath("$.history[1].periodStart").value("2026-04-10"))
                .andExpect(jsonPath("$.history[1].spent").value("7000.00"));
        browser.get(URL + "/" + id + "?periods=1").andExpect(jsonPath("$.history.length()").value(1));
        expectError(browser.get(URL + "/" + id + "?periods=25"), 400, "VALIDATION_FAILED", "periods");

        long trip = create(null, "1000000", "CUSTOM", "2026-05-30", "2026-06-02");
        browser.get(URL + "/" + trip).andExpect(jsonPath("$.isActive").value(false)).andExpect(jsonPath("$.currentPeriod").value(nullValue()))
                .andExpect(jsonPath("$.history.length()").value(1)).andExpect(jsonPath("$.history[0].spent").value("1250000.00"));
    }

    @Test
    void newPeriodStartsAtMidnightInVietnam() throws Exception {
        create(food, "1000000", "MONTHLY", "2026-01-01", null);
        spend(food, 5_000, "2026-06-15");
        clock.set(Instant.parse("2026-06-30T16:59:59Z"));
        browser.get(URL).andExpect(jsonPath("$[0].currentPeriod.spent").value("5000.00"));
        clock.set(Instant.parse("2026-06-30T17:00:00Z"));
        browser.get(URL).andExpect(jsonPath("$[0].currentPeriod.periodStart").value("2026-07-01"))
                .andExpect(jsonPath("$[0].currentPeriod.spent").value("0.00")).andExpect(jsonPath("$[0].currentPeriod.usagePercent").value("0.00"));
    }

    @Test
    void budgetCanBeEditedAndDeleted() throws Exception {
        long id = create(food, "1000000", "MONTHLY", "2026-06-01", null);
        spend(shopping, 300_000, "2026-06-10");
        browser.put(URL + "/" + id, body(" Mua sắm tuần ", shopping, "600000", "WEEKLY", "2026-06-08", "2026-12-31")).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mua sắm tuần")).andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.currentPeriod.periodStart").value("2026-06-15")).andExpect(jsonPath("$.currentPeriod.spent").value("0.00"));
        expectError(browser.put(URL + "/" + id, body("Cũ", food, "1", "MONTHLY", "2026-06-01", null)), 409, "CONCURRENT_MODIFICATION", null);
        browser.get(URL + "/" + id).andExpect(jsonPath("$.name").value("Mua sắm tuần")).andExpect(jsonPath("$.endDate").value("2026-12-31"));
        browser.delete(URL + "/" + id).andExpect(status().isNoContent());
        expectError(browser.get(URL + "/" + id), 404, "NOT_FOUND", null);
        browser.get("/api/v1/transactions").andExpect(jsonPath("$.items[0].amount").value("300000.00"));
    }

    /** T-BUD-4 */
    @Test
    void onlyOneRepeatingBudgetPerCategoryAndPeriod() throws Exception {
        create(food, "1", "MONTHLY", "2026-06-01", null);
        create(null, "1", "MONTHLY", "2026-06-01", null);
        long weekly = create(food, "1", "WEEKLY", "2026-06-01", null);
        create(shopping, "1", "MONTHLY", "2026-06-01", null);
        create(food, "1", "CUSTOM", "2026-06-01", "2026-06-02");
        create(food, "1", "CUSTOM", "2026-06-01", "2026-06-02");
        expectError(browser.post(URL, body("Lặp", food, "2", "MONTHLY", "2027-01-01", null)), 409, "BUDGET_DUPLICATE", null);
        expectError(browser.post(URL, body("Lặp", null, "2", "MONTHLY", "2027-01-01", null)), 409, "BUDGET_DUPLICATE", null);
        expectError(browser.put(URL + "/" + weekly, body("Lặp", food, "2", "MONTHLY", "2026-06-01", null)), 409, "BUDGET_DUPLICATE", null);
    }

    @Test
    void categoryMustBeAnActiveExpenseCategoryUnlessAlreadyUsed() throws Exception {
        expectError(browser.post(URL, body("X", money.category(user, "Lương", "INCOME"), "1", "MONTHLY", "2026-06-01", null)),
                422, "CATEGORY_TYPE_MISMATCH", "categoryId");
        long id = create(food, "1000", "MONTHLY", "2026-06-01", null);
        browser.post("/api/v1/categories/" + food + "/archive", null).andExpect(status().isOk());
        expectError(browser.post(URL, body("X", food, "1", "WEEKLY", "2026-06-01", null)), 422, "CATEGORY_ARCHIVED", "categoryId");
        browser.put(URL + "/" + id, body("Vẫn sửa được", food, "2000", "MONTHLY", "2026-06-01", null)).andExpect(status().isOk())
                .andExpect(jsonPath("$.category.status").value("ARCHIVED"));
    }

    @Test
    void categoryWithABudgetCannotBeDeletedOrChangeType() throws Exception {
        long id = create(food, "1000", "MONTHLY", "2026-06-01", null);
        String category = "/api/v1/categories/" + food;
        expectError(browser.delete(category), 409, "CATEGORY_IN_USE", null);
        expectError(browser.put(category, """
                {"name": "Ăn uống", "type": "INCOME", "icon": "coffee", "color": "#A1B2C3"}"""), 409, "CATEGORY_TYPE_CHANGE_NOT_ALLOWED", null);
        spend(food, 1_000, "2026-06-15");
        expectError(browser.delete(category), 409, "CATEGORY_HAS_TRANSACTIONS", null);
        browser.delete(URL + "/" + id).andExpect(status().isNoContent());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "\"Tháng\" | \" \" | name",
            "\"1000\" | \"0\" | amount",
            "\"1000\" | \"-5\" | amount",
            "\"1000\" | \"10.5\" | amount",
            "\"MONTHLY\" | \"DAILY\" | period",
            "\"MONTHLY\" | \"CUSTOM\" | endDate",
            "\"2026-06-01\" | null | startDate",
            "\"2026-06-01\" | \"+999999999-01-01\" | startDate",
            "\"endDate\": null | \"endDate\": \"2026-05-31\" | endDate",
            "\"endDate\": null | \"endDate\": \"+999999999-01-01\" | endDate"})
    void invalidInputNamesTheField(String original, String replacement, String field) throws Exception {
        expectError(browser.post(URL, body("Tháng", null, "1000", "MONTHLY", "2026-06-01", null).replace(original, replacement)),
                400, "VALIDATION_FAILED", field);
    }

    @Test
    void rejectsAnUnusableReferenceDate() throws Exception {
        expectError(browser.get(URL + "?date=+999999999-01-01"), 400, "VALIDATION_FAILED", "date");
    }

    /** T-AUTH-5 */
    @Test
    void otherUsersBudgetsAndCategoriesAreInvisible() throws Exception {
        long id = create(null, "1000", "MONTHLY", "2026-06-01", null);
        Browser stranger = Browser.registered(mvc);
        String path = URL + "/" + id;
        spend(food, 500, "2026-06-15");
        stranger.get(URL).andExpect(jsonPath("$.length()").value(0));
        expectError(stranger.get(path), 404, "NOT_FOUND", null);
        expectError(stranger.put(path, body("X", null, "1", "MONTHLY", "2026-06-01", null)), 404, "NOT_FOUND", null);
        expectError(stranger.delete(path), 404, "NOT_FOUND", null);
        expectError(stranger.post(URL, body("X", food, "1", "MONTHLY", "2026-06-01", null)), 404, "NOT_FOUND", "categoryId");
        stranger.post(URL, body("Của tôi", null, "1000", "MONTHLY", "2026-06-01", null)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentPeriod.spent").value("0.00"));
        browser.get(path).andExpect(jsonPath("$.currentPeriod.spent").value("500.00"));
        new Browser(mvc).get(URL).andExpect(status().isUnauthorized());
    }
}
