package vn.finora.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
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

@IntegrationTest
class WalletReportTest {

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

    /** Ví ngân hàng có số dư đầu kỳ 1.000.000 ₫ ghi ngày 01/06/2026; hôm nay là 15/06/2026. */
    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        money = new MoneyFixtures(jdbc);
        browser = Browser.registered(mvc);
        user = MoneyFixtures.userId(browser);
        bank = money.wallet(user, "BANK", 1_000_000);
        cash = money.wallet(user, "CASH", 0);
        food = money.category(user, "Ăn uống", "EXPENSE");
    }

    private long create(String type, long wallet, Long to, Long category, String amount, String date) throws Exception {
        String json = """
                {"clientRequestId": "%s", "type": "%s", "walletId": %d, "toWalletId": %s, "categoryId": %s, "amount": "%s", "transactionDate": "%s"}"""
                .formatted(UUID.randomUUID(), type, wallet, to, category, amount, date);
        return ((Number) JsonPath.read(browser.post("/api/v1/transactions", json).andExpect(status().isCreated()).andReturn()
                .getResponse().getContentAsString(), "$.id")).longValue();
    }

    private static ResultActions report(Browser browser, long wallet, String from, String to) throws Exception {
        return browser.get("/api/v1/reports/wallet?walletId=%d&from=%s&to=%s".formatted(wallet, from, to));
    }

    private List<String> balances(long wallet, String from, String to) throws Exception {
        return JsonPath.read(report(browser, wallet, from, to).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(),
                "$.balanceSeries[*].balance");
    }

    @Test
    void everyKindOfTransactionMovesTheBalanceAndQuietDaysKeepIt() throws Exception {
        create("EXPENSE", bank, null, food, "200000", "2026-06-09"); // trước khoảng
        create("EXPENSE", bank, null, food, "100000", "2026-06-10");
        create("INCOME", bank, null, money.category(user, "Lương", "INCOME"), "300000", "2026-06-12");
        create("EXPENSE", bank, null, food, "50000", "2026-06-12");
        create("TRANSFER", bank, cash, null, "1000000", "2026-06-13");
        create("EXPENSE", bank, null, food, "777", "2026-06-15"); // sau khoảng

        report(browser, bank, "2026-06-10", "2026-06-14").andExpect(status().isOk())
                .andExpect(jsonPath("$.wallet.id").value(bank)).andExpect(jsonPath("$.wallet.type").value("BANK"))
                .andExpect(jsonPath("$.from").value("2026-06-10")).andExpect(jsonPath("$.to").value("2026-06-14"))
                .andExpect(jsonPath("$.openingBalance").value("800000.00"))
                .andExpect(jsonPath("$.closingBalance").value("-50000.00"))
                .andExpect(jsonPath("$.balanceSeries[0].date").value("2026-06-10"));
        assertThat(balances(bank, "2026-06-10", "2026-06-14"))
                .containsExactly("700000.00", "700000.00", "950000.00", "-50000.00", "-50000.00");
        assertThat(balances(cash, "2026-06-12", "2026-06-14")).containsExactly("0.00", "1000000.00", "1000000.00");
    }

    @Test
    void splitsMovementsByTypeAndListsEveryEntryWithItsBalance() throws Exception {
        create("EXPENSE", bank, null, food, "200000", "2026-06-09"); // trước khoảng
        create("TRANSFER", bank, cash, null, "1000000", "2026-06-13");
        long rent = create("EXPENSE", bank, null, food, "100000", "2026-06-10");
        create("INCOME", bank, null, money.category(user, "Lương", "INCOME"), "300000", "2026-06-10");
        create("TRANSFER", cash, bank, null, "40000", "2026-06-14");

        report(browser, bank, "2026-06-10", "2026-06-14").andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIn").value("340000.00")).andExpect(jsonPath("$.totalOut").value("1100000.00"))
                .andExpect(jsonPath("$.byType.INCOME").value("300000.00")).andExpect(jsonPath("$.byType.EXPENSE").value("-100000.00"))
                .andExpect(jsonPath("$.byType.TRANSFER").value("-960000.00")).andExpect(jsonPath("$.byType.ADJUSTMENT").value("0.00"))
                .andExpect(jsonPath("$.openingBalance").value("800000.00")).andExpect(jsonPath("$.closingBalance").value("40000.00"))
                .andExpect(jsonPath("$.entries.totalElements").value(4))
                .andExpect(jsonPath("$.entries.items[*].amount").value(contains("-100000.00", "300000.00", "-1000000.00", "40000.00")))
                .andExpect(jsonPath("$.entries.items[*].balanceAfter").value(contains("700000.00", "1000000.00", "0.00", "40000.00")))
                .andExpect(jsonPath("$.entries.items[0].transactionId").value(rent))
                .andExpect(jsonPath("$.entries.items[0].displayTitle").value("Ăn uống"))
                .andExpect(jsonPath("$.entries.items[2].type").value("TRANSFER"));

        // Số dư ở trang sau vẫn cộng tiếp từ trang trước
        browser.get("/api/v1/reports/wallet?walletId=%d&from=2026-06-10&to=2026-06-14&page=1&size=3".formatted(bank))
                .andExpect(jsonPath("$.entries.totalPages").value(2)).andExpect(jsonPath("$.entries.items.length()").value(1))
                .andExpect(jsonPath("$.entries.items[0].balanceAfter").value("40000.00"));
    }

    @Test
    void lastPointIsTheCurrentBalanceEvenAfterEditsAndDeletes() throws Exception {
        long lunch = create("EXPENSE", bank, null, food, "100000", "2026-06-10");
        create("EXPENSE", bank, null, food, "30000", "2026-06-11");
        browser.delete("/api/v1/transactions/" + lunch).andExpect(status().isOk());
        money.adjust(user, bank, 5_000);
        assertThat(balances(bank, "2026-06-10", "2026-06-15"))
                .containsExactly("1005000.00", "975000.00", "975000.00", "975000.00", "975000.00", "975000.00");
        assertThat(money.balance(bank)).isEqualTo(975_000);
    }

    @Test
    void balanceIsZeroBeforeTheFirstEntry() throws Exception {
        assertThat(balances(bank, "2026-05-31", "2026-06-01")).containsExactly("0.00", "1000000.00");
        assertThat(balances(bank, "2026-05-01", "2026-05-02")).containsExactly("0.00", "0.00");
    }

    @Test
    void archivedWalletKeepsItsHistory() throws Exception {
        money.archiveWallet(bank);
        assertThat(balances(bank, "2026-06-15", "2026-06-15")).containsExactly("1000000.00");
    }

    @Test
    void walletOfSomeoneElseIsNotFound() throws Exception {
        report(Browser.registered(mvc), bank, "2026-06-01", "2026-06-15").andExpect(status().isNotFound());
        report(new Browser(mvc), bank, "2026-06-01", "2026-06-15").andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @CsvSource({
            "from=2026-06-01&to=2026-06-02, 400, VALIDATION_FAILED, walletId",
            "walletId=1&to=2026-06-02, 400, VALIDATION_FAILED, from",
            "walletId=1&from=2026-06-02&to=2026-06-01, 400, VALIDATION_FAILED, to",
            "walletId=1&from=2021-06-15&to=2026-06-15, 422, REPORT_RANGE_TOO_LARGE, to"})
    void rejectsBadParameters(String query, int status, String code, String field) throws Exception {
        browser.get("/api/v1/reports/wallet?" + query).andExpect(status().is(status))
                .andExpect(jsonPath("$.code").value(code)).andExpect(jsonPath("$.errors[0].field").value(field));
    }
}
