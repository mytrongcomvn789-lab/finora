package vn.finora.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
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

@IntegrationTest
class WalletApiTest {

    private static final String URL = "/api/v1/wallets";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private MoneyFixtures money;
    private Browser browser;
    private long user;
    private long food;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        money = new MoneyFixtures(jdbc);
        browser = Browser.registered(mvc);
        user = MoneyFixtures.userId(browser);
        food = money.category(user, "Ăn uống", "EXPENSE");
    }

    @AfterEach
    void ledgerAlwaysReconciles() {
        money.assertReconciled(user);
    }

    private static long id(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private long create(String type, String initialBalance) throws Exception {
        return id(browser.post(URL, """
                {"name": "Ví", "type": "%s", "initialBalance": "%s"}""".formatted(type, initialBalance)).andExpect(status().isCreated()));
    }

    private ResultActions update(long id, long version, String name, String type, String initialBalance) throws Exception {
        return browser.put(URL + "/" + id, """
                {"version": %d, "name": "%s", "type": "%s", "initialBalance": "%s"}""".formatted(version, name, type, initialBalance));
    }

    private static String adjustment(UUID key, String actual) {
        return """
                {"clientRequestId": "%s", "actualBalance": "%s"}""".formatted(key, actual);
    }

    private ResultActions adjust(long id, String actual) throws Exception {
        return browser.post(URL + "/" + id + "/adjustments", adjustment(UUID.randomUUID(), actual));
    }

    private long spend(long wallet, long amount) throws Exception {
        return id(browser.post("/api/v1/transactions", """
                {"clientRequestId": "%s", "type": "EXPENSE", "walletId": %d, "categoryId": %d, "amount": "%d", "transactionDate": "2026-06-15"}"""
                .formatted(UUID.randomUUID(), wallet, food, amount)).andExpect(status().isCreated()));
    }

    private static void expectError(ResultActions result, int status, String code) throws Exception {
        result.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
    }

    private int openings(long wallet) {
        return jdbc.queryForObject("SELECT count(*) FROM transactions WHERE wallet_id = ? AND is_opening_balance", Integer.class, wallet);
    }

    /** T-TX-8. */
    @Test
    void creatingRecordsTheOpeningBalanceAsAnAdjustment() throws Exception {
        long id = id(browser.post(URL, """
                {"name": " Vietcombank ", "type": "BANK", "description": "  ", "initialBalance": "5000000"}""").andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Vietcombank")).andExpect(jsonPath("$.description").value(nullValue()))
                .andExpect(jsonPath("$.initialBalance").value("5000000.00")).andExpect(jsonPath("$.currentBalance").value("5000000.00"))
                .andExpect(jsonPath("$.currency").value("VND")).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.isNegative").value(false)).andExpect(jsonPath("$.linkedGoalId").value(nullValue()))
                .andExpect(jsonPath("$.archivedAt").value(nullValue())).andExpect(jsonPath("$.version").value(0)));
        browser.get("/api/v1/transactions?walletId=" + id).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].type").value("ADJUSTMENT")).andExpect(jsonPath("$.items[0].isOpeningBalance").value(true))
                .andExpect(jsonPath("$.items[0].displayTitle").value("Số dư đầu kỳ"))
                .andExpect(jsonPath("$.items[0].transactionDate").value("2026-06-15"));

        long empty = id(browser.post(URL, "{\"name\": \"Tiền mặt\", \"type\": \"CASH\"}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.initialBalance").value("0.00")).andExpect(jsonPath("$.currentBalance").value("0.00")));
        assertThat(openings(empty)).isZero();
    }

    @Test
    void ordinaryWalletMayStartNegativeButSavingsMayNot() throws Exception {
        long id = create("OTHER", "-200000");
        browser.get(URL + "/" + id).andExpect(jsonPath("$.isNegative").value(true)).andExpect(jsonPath("$.currentBalance").value("-200000.00"));
        expectError(browser.post(URL, "{\"name\": \"Sổ\", \"type\": \"SAVINGS\", \"initialBalance\": \"-1\"}"), 422, "SAVINGS_BALANCE_NEGATIVE");
        browser.get(URL).andExpect(jsonPath("$.items.length()").value(1));
    }

    @Test
    void openingBalanceCanBeAddedChangedAndRemoved() throws Exception {
        long id = create("BANK", "0");
        spend(id, 30_000);
        update(id, 0, "Ví", "BANK", "100000").andExpect(status().isOk()).andExpect(jsonPath("$.currentBalance").value("70000.00"));
        update(id, 1, "Ví", "BANK", "150000").andExpect(status().isOk()).andExpect(jsonPath("$.currentBalance").value("120000.00"))
                .andExpect(jsonPath("$.initialBalance").value("150000.00"));
        assertThat(openings(id)).isOne();
        update(id, 2, "Ví", "BANK", "0").andExpect(status().isOk()).andExpect(jsonPath("$.currentBalance").value("-30000.00"));
        assertThat(openings(id)).isZero();
    }

    /** Số dư đầu kỳ không nằm ở bảng ví, nhưng form cũ vẫn không được âm thầm đưa nó về giá trị trước. */
    @Test
    void staleFormCannotRevertANewerOpeningBalance() throws Exception {
        long id = create("BANK", "100000");
        update(id, 0, "Ví", "BANK", "500000").andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
        expectError(update(id, 0, "Tên mới", "BANK", "100000"), 409, "CONCURRENT_MODIFICATION");
        assertThat(money.balance(id)).isEqualTo(500_000);
    }

    @ParameterizedTest
    @CsvSource({
            // số dư trước khi sửa = đầu kỳ − 40000
            "BANK, 100000, SAVINGS, 40000, 0",
            "BANK, 100000, SAVINGS, 39999, ",
            "BANK, 0, SAVINGS, 50000, 10000",
            "BANK, 0, SAVINGS, 0, ",
            "SAVINGS, 100000, BANK, 0, -40000",
            "SAVINGS, 100000, SAVINGS, 40000, 0",
            "SAVINGS, 100000, SAVINGS, 0, "})
    void typeAndOpeningBalanceChangeTogether(String oldType, String oldOpening, String newType, String newOpening, Long expected) throws Exception {
        long id = create(oldType, oldOpening);
        spend(id, 40_000);
        ResultActions result = update(id, 0, "Ví", newType, newOpening);
        if (expected == null) {
            expectError(result, 422, "SAVINGS_BALANCE_NEGATIVE");
            browser.get(URL + "/" + id).andExpect(jsonPath("$.type").value(oldType)).andExpect(jsonPath("$.version").value(0));
        } else {
            result.andExpect(status().isOk()).andExpect(jsonPath("$.type").value(newType));
            assertThat(money.balance(id)).isEqualTo(expected);
        }
    }

    @Test
    void listFiltersWithoutChangingTheTotal() throws Exception {
        long bank = create("BANK", "1000000");
        long cash = create("CASH", "-50000");
        long old = create("CASH", "700000");
        browser.post(URL + "/" + old + "/archive", null).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ARCHIVED"))
                .andExpect(jsonPath("$.archivedAt").value("2026-06-15T10:00:00+07:00"));
        browser.get(URL).andExpect(jsonPath("$.items[*].id").value(contains((int) bank, (int) cash)))
                .andExpect(jsonPath("$.totalBalance").value("950000.00"));
        browser.get(URL + "?status=ALL&type=CASH").andExpect(jsonPath("$.items[*].id").value(contains((int) cash, (int) old)))
                .andExpect(jsonPath("$.items[1].initialBalance").value("700000.00")).andExpect(jsonPath("$.totalBalance").value("950000.00"));
        browser.get(URL + "?status=ARCHIVED&type=BANK&type=CASH").andExpect(jsonPath("$.items.length()").value(1));
        expectError(browser.get(URL + "?status=DELETED"), 400, "VALIDATION_FAILED");
        Browser.registered(mvc).get(URL).andExpect(jsonPath("$.items").isEmpty()).andExpect(jsonPath("$.totalBalance").value("0.00"));
    }

    @Test
    void archivingIsIdempotentAndClearsTheDefaultWallet() throws Exception {
        long id = create("BANK", "0");
        jdbc.update("UPDATE user_preferences SET default_wallet_id = ? WHERE user_id = ?", id, user);
        browser.post(URL + "/" + id + "/archive", null).andExpect(jsonPath("$.version").value(1));
        browser.post(URL + "/" + id + "/archive", null).andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
        browser.get("/api/v1/settings").andExpect(jsonPath("$.defaultWalletId").value(nullValue()));
        expectError(adjust(id, "5"), 422, "WALLET_ARCHIVED");
        update(id, 1, "Tên khác", "BANK", "0").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ARCHIVED"));
        browser.post(URL + "/" + id + "/unarchive", null).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.archivedAt").value(nullValue()));
        adjust(id, "5").andExpect(status().isCreated());
    }

    /** T-TX-9. */
    @Test
    void walletWithTransactionsCannotBeDeleted() throws Exception {
        long id = create("BANK", "100000");
        long other = create("CASH", "0");
        spend(id, 1000);
        expectError(browser.delete(URL + "/" + id), 409, "WALLET_HAS_TRANSACTIONS");
        browser.post("/api/v1/transactions", """
                {"clientRequestId": "%s", "type": "TRANSFER", "walletId": %d, "toWalletId": %d, "amount": "5000", "transactionDate": "2026-06-15"}"""
                .formatted(UUID.randomUUID(), id, other)).andExpect(status().isCreated());
        expectError(browser.delete(URL + "/" + other), 409, "WALLET_HAS_TRANSACTIONS"); // chỉ là ví đích
        long adjusted = create("CASH", "0");
        adjust(adjusted, "10").andExpect(status().isCreated());
        expectError(browser.delete(URL + "/" + adjusted), 409, "WALLET_HAS_TRANSACTIONS");
    }

    /** T-TX-9. */
    @Test
    void unusedWalletIsDeletedWithItsOpeningBalanceAndDeletedTransactions() throws Exception {
        long id = create("SAVINGS", "100000");
        long bank = create("BANK", "50000");
        jdbc.update("UPDATE user_preferences SET default_wallet_id = ? WHERE user_id = ?", id, user);
        long spent = spend(id, 1000);
        long transfer = id(browser.post("/api/v1/transactions", """
                {"clientRequestId": "%s", "type": "TRANSFER", "walletId": %d, "toWalletId": %d, "amount": "5000", "transactionDate": "2026-06-15"}"""
                .formatted(UUID.randomUUID(), bank, id)).andExpect(status().isCreated()));
        browser.delete("/api/v1/transactions/" + spent).andExpect(status().isOk());
        browser.delete("/api/v1/transactions/" + transfer).andExpect(status().isOk());

        browser.delete(URL + "/" + id).andExpect(status().isNoContent());
        expectError(browser.get(URL + "/" + id), 404, "NOT_FOUND");
        expectError(browser.post("/api/v1/transactions/" + transfer + "/restore", null), 404, "NOT_FOUND");
        browser.get("/api/v1/settings").andExpect(jsonPath("$.defaultWalletId").value(nullValue()));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM transactions WHERE user_id = ?", Integer.class, user)).isOne();
        assertThat(money.balance(bank)).isEqualTo(50_000);
    }

    /** T-TX-8. */
    @Test
    void adjustmentRecordsTheSignedDifference() throws Exception {
        long id = create("BANK", "100000");
        browser.post(URL + "/" + id + "/adjustments", """
                {"clientRequestId": "%s", "actualBalance": "80000", "transactionDate": "2026-06-10", "note": "Đếm lại"}""".formatted(UUID.randomUUID()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.type").value("ADJUSTMENT")).andExpect(jsonPath("$.amount").value("-20000.00"))
                .andExpect(jsonPath("$.title").value("Điều chỉnh số dư")).andExpect(jsonPath("$.isOpeningBalance").value(false))
                .andExpect(jsonPath("$.note").value("Đếm lại")).andExpect(jsonPath("$.transactionDate").value("2026-06-10"));
        adjust(id, "-5000").andExpect(jsonPath("$.amount").value("-85000.00")).andExpect(jsonPath("$.transactionDate").value("2026-06-15"));
        assertThat(money.balance(id)).isEqualTo(-5000);
        expectError(adjust(id, "-5000"), 422, "ADJUSTMENT_NO_DIFFERENCE");
        expectError(browser.post(URL + "/" + id + "/adjustments", """
                {"clientRequestId": "%s", "actualBalance": "1", "transactionDate": "2026-06-16"}""".formatted(UUID.randomUUID())),
                422, "TRANSACTION_DATE_IN_FUTURE");
        expectError(adjust(create("SAVINGS", "10"), "-1"), 422, "SAVINGS_BALANCE_NEGATIVE");
        browser.post(URL + "/" + id + "/adjustments", "{}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.length()").value(2));
    }

    @Test
    void resentAdjustmentReturnsTheFirstOne() throws Exception {
        long id = create("BANK", "0");
        String body = adjustment(UUID.randomUUID(), "70000");
        long first = id(browser.post(URL + "/" + id + "/adjustments", body).andExpect(status().isCreated()));
        browser.post(URL + "/" + id + "/adjustments", body).andExpect(status().isOk()).andExpect(header().string("Idempotent-Replay", "true"))
                .andExpect(jsonPath("$.id").value(first));
        assertThat(money.balance(id)).isEqualTo(70_000);
    }

    @Test
    void invalidInputNamesTheFields() throws Exception {
        browser.post(URL, "{\"name\": \"  \", \"description\": \"" + "x".repeat(501) + "\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("name", "type", "description")));
        browser.post(URL, "{\"name\": \"A\", \"type\": \"CASH\", \"initialBalance\": \"1.5\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("initialBalance"));
        browser.put(URL + "/" + create("CASH", "0"), "{\"name\": \"A\", \"type\": \"CASH\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("version", "initialBalance")));
    }

    @Test
    void otherUsersWalletIsInvisible() throws Exception {
        long id = create("BANK", "100000");
        String path = URL + "/" + id;
        Browser stranger = Browser.registered(mvc);
        expectError(stranger.get(path), 404, "NOT_FOUND");
        expectError(stranger.put(path, "{\"version\": 0, \"name\": \"X\", \"type\": \"BANK\", \"initialBalance\": \"0\"}"), 404, "NOT_FOUND");
        expectError(stranger.delete(path), 404, "NOT_FOUND");
        expectError(stranger.post(path + "/archive", null), 404, "NOT_FOUND");
        expectError(stranger.post(path + "/unarchive", null), 404, "NOT_FOUND");
        expectError(stranger.post(path + "/adjustments", adjustment(UUID.randomUUID(), "1")), 404, "NOT_FOUND");
        stranger.get("/api/v1/transactions?walletId=" + id).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        browser.get(path).andExpect(jsonPath("$.currentBalance").value("100000.00")).andExpect(jsonPath("$.version").value(0));
    }
}
