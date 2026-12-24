package vn.finora.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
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
class IncomeExpenseReportTest {

    private static final String JUNE = "from=2026-06-01&to=2026-06-30";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private Browser browser;
    private long bank;
    private long cash;
    private long food;
    private long shopping;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        MoneyFixtures money = new MoneyFixtures(jdbc);
        browser = Browser.registered(mvc);
        long user = MoneyFixtures.userId(browser);
        bank = money.wallet(user, "BANK", 10_000_000);
        cash = money.wallet(user, "CASH", 500_000);
        food = money.category(user, "Ăn uống", "EXPENSE");
        shopping = money.category(user, "Mua sắm", "EXPENSE");
        long salary = money.category(user, "Lương", "INCOME");
        create("INCOME", bank, null, salary, 9_000_000, "2026-06-05");
        create("EXPENSE", bank, null, food, 100_000, "2026-06-07"); // Chủ nhật
        create("EXPENSE", cash, null, food, 200_000, "2026-06-08"); // thứ Hai
        create("EXPENSE", bank, null, shopping, 700_000, "2026-06-15");
        create("EXPENSE", bank, null, food, 55_000, "2026-05-31");
        create("TRANSFER", bank, cash, null, 1_000_000, "2026-06-10");
        money.adjust(user, cash, -3_000);
    }

    private void create(String type, long wallet, Long to, Long category, long amount, String date) throws Exception {
        browser.post("/api/v1/transactions", """
                {"clientRequestId": "%s", "type": "%s", "walletId": %d, "toWalletId": %s, "categoryId": %s, "amount": "%d", "transactionDate": "%s"}"""
                .formatted(UUID.randomUUID(), type, wallet, to, category, amount, date)).andExpect(status().isCreated());
    }

    private ResultActions report(String name, String query) throws Exception {
        return browser.get("/api/v1/reports/" + name + "?" + query);
    }

    @Test
    void groupsByWeekStartingOnMonday() throws Exception {
        report("income-expense", JUNE + "&groupBy=WEEK").andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-06-01")).andExpect(jsonPath("$.groupBy").value("WEEK"))
                .andExpect(jsonPath("$.totalIncome").value("9000000.00")).andExpect(jsonPath("$.totalExpense").value("1000000.00"))
                .andExpect(jsonPath("$.netCashFlow").value("8000000.00"))
                .andExpect(jsonPath("$.series[*].bucket").value(contains("2026-06-01", "2026-06-08", "2026-06-15", "2026-06-22", "2026-06-29")))
                .andExpect(jsonPath("$.series[*].expense").value(contains("100000.00", "200000.00", "700000.00", "0.00", "0.00")))
                .andExpect(jsonPath("$.series[0].net").value("8900000.00"));
    }

    @Test
    void firstWeekOnlyCountsDaysInsideTheRange() throws Exception {
        report("income-expense", "from=2026-06-07&to=2026-06-08&groupBy=WEEK")
                .andExpect(jsonPath("$.series[*].bucket").value(contains("2026-06-01", "2026-06-08")))
                .andExpect(jsonPath("$.totalIncome").value("0.00")).andExpect(jsonPath("$.totalExpense").value("300000.00"));
    }

    @Test
    void picksAGroupingWhenNoneIsChosen() throws Exception {
        report("income-expense", JUNE).andExpect(jsonPath("$.groupBy").value("DAY")).andExpect(jsonPath("$.series.length()").value(30));
        report("income-expense", "from=2026-01-01&to=2026-12-31").andExpect(jsonPath("$.groupBy").value("MONTH"))
                .andExpect(jsonPath("$.series.length()").value(12)).andExpect(jsonPath("$.series[4].expense").value("55000.00"));
    }

    @Test
    void filtersByWalletCategoryAndType() throws Exception {
        report("income-expense", JUNE + "&walletId=" + cash)
                .andExpect(jsonPath("$.totalIncome").value("0.00")).andExpect(jsonPath("$.totalExpense").value("200000.00"));
        report("income-expense", JUNE + "&walletId=%d&walletId=%d&categoryId=%d".formatted(cash, bank, food))
                .andExpect(jsonPath("$.totalIncome").value("0.00")).andExpect(jsonPath("$.totalExpense").value("300000.00"));
        report("income-expense", JUNE + "&type=INCOME")
                .andExpect(jsonPath("$.totalIncome").value("9000000.00")).andExpect(jsonPath("$.totalExpense").value("0.00"));
        // Chuyển tiền và điều chỉnh không bao giờ là thu hay chi, nên lọc theo chúng không có tác dụng
        report("income-expense", JUNE + "&type=TRANSFER&type=ADJUSTMENT")
                .andExpect(jsonPath("$.totalIncome").value("9000000.00")).andExpect(jsonPath("$.totalExpense").value("1000000.00"));
    }

    @Test
    void cashFlowAccumulates() throws Exception {
        report("cash-flow", "from=2026-05-01&to=2026-07-31&groupBy=MONTH").andExpect(status().isOk())
                .andExpect(jsonPath("$.series[*].net").value(contains("-55000.00", "8000000.00", "0.00")))
                .andExpect(jsonPath("$.series[*].cumulativeNet").value(contains("-55000.00", "7945000.00", "7945000.00")));
        report("cash-flow", "from=2026-05-01&to=2026-07-31&groupBy=MONTH&walletId=" + cash)
                .andExpect(jsonPath("$.series[2].cumulativeNet").value("-200000.00"));
    }

    @Test
    void categoriesIncludeArchivedOnesAndCountTransactions() throws Exception {
        browser.post("/api/v1/categories/" + food + "/archive", "").andExpect(status().isOk());
        report("category", JUNE + "&categoryType=EXPENSE").andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryType").value("EXPENSE")).andExpect(jsonPath("$.total").value("1000000.00"))
                .andExpect(jsonPath("$.items[*].name").value(contains("Mua sắm", "Ăn uống")))
                .andExpect(jsonPath("$.items[*].percent").value(contains("70.00", "30.00")))
                .andExpect(jsonPath("$.items[1].status").value("ARCHIVED")).andExpect(jsonPath("$.items[1].transactionCount").value(2))
                .andExpect(jsonPath("$.items[1].icon").isNotEmpty()).andExpect(jsonPath("$.items[1].color").isNotEmpty());
        report("category", JUNE + "&categoryType=EXPENSE&walletId=" + cash)
                .andExpect(jsonPath("$.items.length()").value(1)).andExpect(jsonPath("$.items[0].percent").value("100.00"));
        report("category", JUNE + "&categoryType=INCOME").andExpect(jsonPath("$.items[*].name").value(contains("Lương")));
        report("category", "from=2026-01-01&to=2026-01-31&categoryType=INCOME")
                .andExpect(jsonPath("$.total").value("0.00")).andExpect(jsonPath("$.items").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"income-expense", "cash-flow", "category"})
    void neverShowsDataOfSomeoneElse(String name) throws Exception {
        String query = JUNE + "&categoryType=EXPENSE&walletId=%d&categoryId=%d".formatted(bank, food);
        Browser other = Browser.registered(mvc);
        String json = other.get("/api/v1/reports/" + name + "?" + query).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(json).doesNotContain("Ăn uống").doesNotContain("00000.00");
        new Browser(mvc).get("/api/v1/reports/" + name + "?" + query).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @CsvSource({
            "income-expense, to=2026-06-30, 400, VALIDATION_FAILED, from",
            "income-expense, from=2026-06-01&to=2026-06-30&groupBy=HOUR, 400, VALIDATION_FAILED, groupBy",
            "income-expense, from=2026-06-01&to=2026-06-30&walletId=x, 400, VALIDATION_FAILED, walletId",
            "cash-flow, from=2021-06-15&to=2026-06-15, 422, REPORT_RANGE_TOO_LARGE, to",
            "category, from=2026-06-01&to=2026-06-30, 400, VALIDATION_FAILED, categoryType"})
    void rejectsBadParameters(String name, String query, int status, String code, String field) throws Exception {
        report(name, query).andExpect(status().is(status))
                .andExpect(jsonPath("$.code").value(code)).andExpect(jsonPath("$.errors[0].field").value(field));
    }
}
