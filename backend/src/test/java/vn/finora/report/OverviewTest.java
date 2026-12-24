package vn.finora.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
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
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.support.MoneyFixtures;
import vn.finora.support.MutableClock;
import vn.finora.support.TestClock;

@IntegrationTest
class OverviewTest {

    private static final String URL = "/api/v1/reports/overview";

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
    private long salary;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        money = new MoneyFixtures(jdbc);
        browser = Browser.registered(mvc);
        user = MoneyFixtures.userId(browser);
        bank = money.wallet(user, "BANK", 10_000_000);
        cash = money.wallet(user, "CASH", 0);
        food = money.category(user, "Ăn uống", "EXPENSE");
        shopping = money.category(user, "Mua sắm", "EXPENSE");
        salary = money.category(user, "Lương", "INCOME");
    }

    @AfterEach
    void restoreClock() {
        clock.set(TestClock.START);
    }

    private long create(Browser owner, String type, long wallet, Long to, Long category, long amount, String date) throws Exception {
        String json = """
                {"clientRequestId": "%s", "type": "%s", "walletId": %d, "toWalletId": %s, "categoryId": %s, "amount": "%d", "transactionDate": "%s"}"""
                .formatted(UUID.randomUUID(), type, wallet, to, category, amount, date);
        return ((Number) JsonPath.read(owner.post("/api/v1/transactions", json).andExpect(status().isCreated()).andReturn()
                .getResponse().getContentAsString(), "$.id")).longValue();
    }

    private void spend(long category, long amount, String date) throws Exception {
        create(browser, "EXPENSE", bank, null, category, amount, date);
    }

    private String overview(String query) throws Exception {
        return browser.get(URL + "?" + query).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private static BigDecimal sum(String json, String path) {
        return JsonPath.<List<String>>read(json, path).stream().map(BigDecimal::new).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** T-REP-1. */
    @Test
    void countsOnlyIncomeAndExpenseOfThePeriod() throws Exception {
        create(browser, "INCOME", bank, null, salary, 18_000_000, "2026-06-05");
        spend(food, 100_000, "2026-06-01");
        spend(food, 200_000, "2026-06-15");
        spend(shopping, 600_000, "2026-06-15");
        spend(food, 5_000_000, "2026-05-31"); // tháng trước
        create(browser, "TRANSFER", bank, cash, null, 1_000_000, "2026-06-10");
        money.adjust(user, cash, -1_500_000);
        browser.delete("/api/v1/transactions/" + create(browser, "EXPENSE", bank, null, food, 777, "2026-06-15")).andExpect(status().isOk());

        // Người khác không ảnh hưởng tới số liệu này
        Browser other = Browser.registered(mvc);
        long otherUser = MoneyFixtures.userId(other);
        create(other, "EXPENSE", money.wallet(otherUser, "CASH", -9), null, money.category(otherUser, "Ăn uống", "EXPENSE"), 999, "2026-06-15");

        String json = overview("");
        browser.get(URL)
                .andExpect(jsonPath("$.from").value("2026-06-01")).andExpect(jsonPath("$.to").value("2026-06-30"))
                .andExpect(jsonPath("$.totalIncome").value("18000000.00"))
                .andExpect(jsonPath("$.totalExpense").value("900000.00"))
                .andExpect(jsonPath("$.netCashFlow").value("17100000.00"))
                // 10tr + 18tr − 0,9tr − 5tr − 1,5tr; chuyển tiền không đổi tổng
                .andExpect(jsonPath("$.totalBalance").value("20600000.00"))
                .andExpect(jsonPath("$.bucketUnit").value("DAY"))
                .andExpect(jsonPath("$.incomeExpenseSeries.length()").value(30))
                .andExpect(jsonPath("$.incomeExpenseSeries[14].bucket").value("2026-06-15"))
                .andExpect(jsonPath("$.incomeExpenseSeries[14].expense").value("800000.00"))
                .andExpect(jsonPath("$.incomeExpenseSeries[14].income").value("0.00"))
                .andExpect(jsonPath("$.expenseByCategory.length()").value(2))
                .andExpect(jsonPath("$.expenseByCategory[0].name").value("Mua sắm"))
                .andExpect(jsonPath("$.expenseByCategory[0].percent").value("66.67"))
                .andExpect(jsonPath("$.expenseByCategory[1].categoryId").value(food))
                .andExpect(jsonPath("$.expenseByCategory[1].total").value("300000.00"))
                .andExpect(jsonPath("$.expenseByCategory[1].percent").value("33.33"))
                .andExpect(jsonPath("$.budgets").isEmpty())
                .andExpect(jsonPath("$.negativeWallets.length()").value(1))
                .andExpect(jsonPath("$.negativeWallets[0].id").value(cash))
                .andExpect(jsonPath("$.negativeWallets[0].currentBalance").value("-500000.00"));
        assertThat(JsonPath.<List<String>>read(json, "$.monthlyExpenseTrend[*].month"))
                .containsExactly("2026-01", "2026-02", "2026-03", "2026-04", "2026-05", "2026-06");
        assertThat(JsonPath.<List<String>>read(json, "$.monthlyExpenseTrend[*].expense"))
                .containsExactly("0.00", "0.00", "0.00", "0.00", "5000000.00", "900000.00");
        // Biểu đồ và thẻ tổng phải ra cùng một số
        assertThat(sum(json, "$.incomeExpenseSeries[*].income")).isEqualByComparingTo("18000000");
        assertThat(sum(json, "$.incomeExpenseSeries[*].expense")).isEqualByComparingTo("900000");
        assertThat(sum(json, "$.expenseByCategory[*].total")).isEqualByComparingTo("900000");
    }

    @Test
    void newUserSeesZerosInsteadOfErrors() throws Exception {
        browser = Browser.registered(mvc);
        browser.get(URL).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBalance").value("0.00")).andExpect(jsonPath("$.netCashFlow").value("0.00"))
                .andExpect(jsonPath("$.expenseByCategory").isEmpty()).andExpect(jsonPath("$.negativeWallets").isEmpty());
    }

    @Test
    void archivedWalletIsLeftOutOfBalanceButItsSpendingStays() throws Exception {
        create(browser, "EXPENSE", cash, null, food, 40_000, "2026-06-15");
        money.archiveWallet(cash);
        browser.get(URL).andExpect(jsonPath("$.totalBalance").value("10000000.00"))
                .andExpect(jsonPath("$.totalExpense").value("40000.00")).andExpect(jsonPath("$.negativeWallets").isEmpty());
    }

    /** T-REP-2. */
    @ParameterizedTest
    @CsvSource({
            // 15/06/2026 là thứ Hai
            "2026-06-15T03:00:00Z, TODAY, 2026-06-15, 2026-06-15",
            "2026-06-15T03:00:00Z, THIS_WEEK, 2026-06-15, 2026-06-21",
            "2026-06-15T03:00:00Z, LAST_MONTH, 2026-05-01, 2026-05-31",
            // 23:30 ngày 31/12 và 00:30 ngày 01/01 giờ Việt Nam
            "2026-12-31T16:30:00Z, TODAY, 2026-12-31, 2026-12-31",
            "2026-12-31T16:30:00Z, THIS_MONTH, 2026-12-01, 2026-12-31",
            "2026-12-31T17:30:00Z, TODAY, 2027-01-01, 2027-01-01",
            "2026-12-31T17:30:00Z, THIS_WEEK, 2026-12-28, 2027-01-03",
            "2026-12-31T17:30:00Z, THIS_MONTH, 2027-01-01, 2027-01-31",
            "2026-12-31T17:30:00Z, LAST_MONTH, 2026-12-01, 2026-12-31"})
    void rangesFollowVietnamTime(Instant now, String range, String from, String to) throws Exception {
        clock.set(now);
        browser.get(URL + "?range=" + range).andExpect(jsonPath("$.from").value(from)).andExpect(jsonPath("$.to").value(to));
    }

    /** T-REP-2. */
    @Test
    void transactionsAroundNewYearFallInTheRightPeriod() throws Exception {
        clock.set(Instant.parse("2026-12-31T17:30:00Z"));
        spend(food, 31_000, "2026-12-31");
        spend(food, 1_000, "2027-01-01");
        browser.get(URL + "?range=THIS_MONTH").andExpect(jsonPath("$.totalExpense").value("1000.00"))
                .andExpect(jsonPath("$.monthlyExpenseTrend[4].expense").value("31000.00"))
                .andExpect(jsonPath("$.monthlyExpenseTrend[5].month").value("2027-01"));
        browser.get(URL + "?range=LAST_MONTH").andExpect(jsonPath("$.totalExpense").value("31000.00"));
        browser.get(URL + "?range=THIS_WEEK").andExpect(jsonPath("$.totalExpense").value("32000.00"));
    }

    @Test
    void longRangesAreGroupedByMonthWithinTheRange() throws Exception {
        spend(food, 5_000, "2026-01-14"); // trước khoảng lọc
        spend(food, 7_000, "2026-01-15");
        spend(food, 9_000, "2026-03-18");
        String json = overview("range=CUSTOM&from=2026-01-15&to=2026-03-18"); // 63 ngày
        assertThat(JsonPath.<String>read(json, "$.bucketUnit")).isEqualTo("MONTH");
        assertThat(JsonPath.<List<String>>read(json, "$.incomeExpenseSeries[*].bucket")).containsExactly("2026-01-01", "2026-02-01", "2026-03-01");
        assertThat(JsonPath.<List<String>>read(json, "$.incomeExpenseSeries[*].expense")).containsExactly("7000.00", "0.00", "9000.00");
        assertThat(JsonPath.<String>read(overview("range=CUSTOM&from=2026-01-15&to=2026-03-17"), "$.bucketUnit")).isEqualTo("DAY");
    }

    @ParameterizedTest
    @CsvSource({
            "range=CUSTOM&to=2026-06-01, 400, VALIDATION_FAILED, from",
            "range=CUSTOM&from=2026-06-01, 400, VALIDATION_FAILED, to",
            "range=CUSTOM&from=2026-06-02&to=2026-06-01, 400, VALIDATION_FAILED, to",
            "range=CUSTOM&from=2026-06-31&to=2026-07-01, 400, VALIDATION_FAILED, from",
            "range=CUSTOM&from=+999999999-12-31&to=+999999999-12-31, 400, VALIDATION_FAILED, from",
            "range=CUSTOM&from=2021-06-15&to=2026-06-15, 422, REPORT_RANGE_TOO_LARGE, to",
            "range=NEXT_YEAR, 400, VALIDATION_FAILED, range"})
    void rejectsBadRanges(String query, int status, String code, String field) throws Exception {
        browser.get(URL + "?" + query).andExpect(status().is(status))
                .andExpect(jsonPath("$.code").value(code)).andExpect(jsonPath("$.errors[0].field").value(field));
    }

    @Test
    void acceptsExactlyFiveYears() throws Exception {
        assertThat(JsonPath.<List<String>>read(overview("range=CUSTOM&from=2021-06-15&to=2026-06-14"), "$.incomeExpenseSeries[*].bucket")).hasSize(61);
    }

    @Test
    void requiresLogin() throws Exception {
        new Browser(mvc).get(URL).andExpect(status().isUnauthorized());
    }
}
