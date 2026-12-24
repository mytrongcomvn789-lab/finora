package vn.finora.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
class TransactionApiTest {

    private static final String URL = "/api/v1/transactions";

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
    private long salary;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        money = new MoneyFixtures(jdbc);
        browser = Browser.registered(mvc);
        user = MoneyFixtures.userId(browser);
        bank = money.wallet(user, "BANK", 1_000_000);
        cash = money.wallet(user, "CASH", 0);
        food = money.category(user, "Ăn uống", "EXPENSE");
        salary = money.category(user, "Lương", "INCOME");
    }

    @AfterEach
    void ledgerAlwaysReconciles() {
        money.assertReconciled(user);
    }

    private static String body(String extra, String type, long wallet, Object to, Object category, String amount) {
        return """
                {%s, "type": "%s", "walletId": %s, "toWalletId": %s, "categoryId": %s, "amount": "%s", "transactionDate": "2026-06-15"}"""
                .formatted(extra, type, wallet, to, category, amount);
    }

    private static String newBody(String type, long wallet, Object to, Object category, String amount) {
        return body("\"clientRequestId\": \"" + UUID.randomUUID() + "\"", type, wallet, to, category, amount);
    }

    private long create(String type, long wallet, Object to, Object category, String amount) throws Exception {
        return id(browser.post(URL, newBody(type, wallet, to, category, amount)).andExpect(status().isCreated()));
    }

    private static long id(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private ResultActions update(long id, long version, String type, long wallet, Object to, Object category, String amount) throws Exception {
        return browser.put(URL + "/" + id, body("\"version\": " + version, type, wallet, to, category, amount));
    }

    private void expectBalances(long bankBalance, long cashBalance) {
        assertThat(new long[] {money.balance(bank), money.balance(cash)}).containsExactly(bankBalance, cashBalance);
    }

    private static void expectError(ResultActions result, int status, String code) throws Exception {
        result.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
    }

    /** T-TX-1, T-TX-2. */
    @Test
    void incomeExpenseAndTransferMoveBalances() throws Exception {
        create("INCOME", bank, null, salary, "500000");
        expectBalances(1_500_000, 0);
        create("EXPENSE", cash, null, food, "85000");
        expectBalances(1_500_000, -85_000); // ví thường được âm
        create("TRANSFER", bank, cash, null, "200000");
        expectBalances(1_300_000, 115_000); // tổng tài sản không đổi
    }

    @Test
    void responseDescribesTheTransaction() throws Exception {
        String json = """
                {"clientRequestId": "%s", "type": "EXPENSE", "walletId": %d, "categoryId": %d, "amount": "85000",
                 "title": "  ", "note": " Phở bò ", "transactionDate": "2026-06-14"}""".formatted(UUID.randomUUID(), bank, food);
        long id = id(browser.post(URL, json).andExpect(status().isCreated()).andExpect(header().doesNotExist("Idempotent-Replay")));
        browser.get(URL + "/" + id).andExpect(status().isOk())
                .andExpect(jsonPath("$.wallet.name").value("Ví BANK")).andExpect(jsonPath("$.wallet.type").value("BANK"))
                .andExpect(jsonPath("$.toWallet").value(nullValue()))
                .andExpect(jsonPath("$.category.name").value("Ăn uống")).andExpect(jsonPath("$.category.status").value("ACTIVE"))
                .andExpect(jsonPath("$.amount").value("85000.00"))
                .andExpect(jsonPath("$.title").value(nullValue())).andExpect(jsonPath("$.displayTitle").value("Ăn uống"))
                .andExpect(jsonPath("$.note").value("Phở bò")).andExpect(jsonPath("$.transactionDate").value("2026-06-14"))
                .andExpect(jsonPath("$.isOpeningBalance").value(false)).andExpect(jsonPath("$.goalLinks").isEmpty())
                .andExpect(jsonPath("$.deletedAt").value(nullValue())).andExpect(jsonPath("$.version").value(0));
        assertThat(jdbc.queryForObject("SELECT entry_date::text FROM ledger_entries WHERE transaction_id = ?", String.class, id))
                .isEqualTo("2026-06-14");
    }

    /** T-TX-3. */
    @Test
    void editingAmountWalletAndTypeKeepsBalancesRight() throws Exception {
        long id = create("EXPENSE", bank, null, food, "100000");
        update(id, 0, "EXPENSE", bank, null, food, "150000").andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
        expectBalances(850_000, 0);
        update(id, 1, "EXPENSE", cash, null, food, "150000").andExpect(status().isOk());
        expectBalances(1_000_000, -150_000);
        update(id, 2, "TRANSFER", bank, cash, null, "300000").andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value(nullValue())).andExpect(jsonPath("$.displayTitle").value("Chuyển tiền"));
        expectBalances(700_000, 300_000);
        update(id, 3, "TRANSFER", cash, bank, null, "300000").andExpect(status().isOk());
        expectBalances(1_300_000, -300_000);
        update(id, 4, "INCOME", cash, null, salary, "50000").andExpect(status().isOk());
        expectBalances(1_000_000, 50_000);
    }

    @Test
    void staleVersionIsRejected() throws Exception {
        long id = create("EXPENSE", bank, null, food, "100000");
        update(id, 0, "EXPENSE", bank, null, food, "200000").andExpect(status().isOk());
        expectError(update(id, 0, "EXPENSE", bank, null, food, "300000"), 409, "CONCURRENT_MODIFICATION");
        expectBalances(800_000, 0);
    }

    /** T-TX-4. */
    @Test
    void deleteAndRestoreRevertAndReapply() throws Exception {
        long id = create("TRANSFER", bank, cash, null, "200000");
        browser.delete(URL + "/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.deletedAt").value("2026-06-15T10:00:00+07:00"))
                .andExpect(jsonPath("$.undoAvailableUntil").value("2026-06-15T10:00:10+07:00"));
        expectBalances(1_000_000, 0);
        expectError(browser.get(URL + "/" + id), 404, "NOT_FOUND");
        expectError(browser.delete(URL + "/" + id), 404, "NOT_FOUND");
        expectError(update(id, 1, "TRANSFER", bank, cash, null, "1"), 404, "NOT_FOUND");

        clock.advance(Duration.ofDays(2));
        money.archiveWallet(cash);
        jdbc.update("UPDATE categories SET status = 'ARCHIVED' WHERE id = ?", food);
        browser.post(URL + "/" + id + "/restore", null).andExpect(status().isOk()).andExpect(jsonPath("$.deletedAt").value(nullValue()));
        expectBalances(800_000, 200_000);
        browser.get(URL + "/" + id).andExpect(status().isOk());
        expectError(browser.post(URL + "/" + id + "/restore", null), 409, "TRANSACTION_NOT_DELETED");
    }

    /** T-TX-5. */
    @Test
    void resendingReturnsTheFirstTransaction() throws Exception {
        String json = newBody("EXPENSE", bank, null, food, "100000");
        long id = id(browser.post(URL, json).andExpect(status().isCreated()));
        browser.post(URL, json.replace("100000", "999999")).andExpect(status().isOk()).andExpect(header().string("Idempotent-Replay", "true"))
                .andExpect(jsonPath("$.id").value(id)).andExpect(jsonPath("$.amount").value("100000.00"));
        browser.delete(URL + "/" + id);
        browser.post(URL, json).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.deletedAt").isNotEmpty());
        expectBalances(1_000_000, 0);
    }

    @Test
    void sameRequestIdOfAnotherUserIsIndependent() throws Exception {
        String json = newBody("EXPENSE", bank, null, food, "100000");
        browser.post(URL, json).andExpect(status().isCreated());
        Browser other = Browser.registered(mvc);
        long otherUser = MoneyFixtures.userId(other);
        long wallet = money.wallet(otherUser, "CASH", 0);
        long category = money.category(otherUser, "Ăn uống", "EXPENSE");
        String same = json.replace("\"walletId\": " + bank, "\"walletId\": " + wallet).replace("\"categoryId\": " + food, "\"categoryId\": " + category);
        other.post(URL, same).andExpect(status().isCreated());
        money.assertReconciled(otherUser);
    }

    /** T-TX-7. */
    @Test
    void invalidTransactionsAreRejectedWithoutSideEffects() throws Exception {
        long archived = money.wallet(user, "CASH", 0);
        money.archiveWallet(archived);
        expectError(browser.post(URL, newBody("EXPENSE", bank, null, salary, "1")), 422, "CATEGORY_TYPE_MISMATCH");
        expectError(browser.post(URL, newBody("TRANSFER", bank, bank, null, "1")), 422, "TRANSFER_SAME_WALLET");
        expectError(browser.post(URL, newBody("ADJUSTMENT", bank, null, null, "1")), 422, "TRANSACTION_TYPE_NOT_ALLOWED");
        expectError(browser.post(URL, newBody("TRANSFER", bank, archived, null, "1")), 422, "WALLET_ARCHIVED");
        expectError(browser.post(URL, newBody("EXPENSE", bank, null, food, "1").replace("06-15", "06-16")), 422, "TRANSACTION_DATE_IN_FUTURE");
        expectError(browser.post(URL, newBody("EXPENSE", bank, null, food, "0")), 400, "VALIDATION_FAILED");
        expectError(browser.post(URL, newBody("EXPENSE", bank, null, food, "1.5")), 400, "VALIDATION_FAILED");
        browser.post(URL, "{}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.length()").value(5));
        jdbc.update("UPDATE categories SET status = 'ARCHIVED' WHERE id = ?", food);
        expectError(browser.post(URL, newBody("EXPENSE", bank, null, food, "1")), 422, "CATEGORY_ARCHIVED");
        expectBalances(1_000_000, 0);
    }

    /** Đúng cú pháp nhưng PostgreSQL không lưu được: phải báo dữ liệu sai, không phải lỗi hệ thống. */
    @Test
    void valuesTheDatabaseCannotStoreAreInvalidInput() throws Exception {
        String nul = "a\\u0000b"; // viết theo cú pháp JSON
        String huge = "99999999999999999"; // lớn nhất mà một giao dịch ghi được
        create("INCOME", bank, null, salary, huge.replaceFirst("9", "8"));
        long before = money.balance(bank);

        expectError(browser.post(URL, newBody("INCOME", bank, null, salary, huge)), 400, "VALIDATION_FAILED");
        browser.post(URL, newBody("TRANSFER", cash, bank, null, huge)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Số tiền quá lớn, vượt mức Finora lưu được."));
        for (String field : new String[] {"title", "note"}) {
            String body = newBody("EXPENSE", bank, null, food, "1").replace("{", "{\"" + field + "\": \"" + nul + "\", ");
            browser.post(URL, body).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Nội dung có ký tự không hợp lệ."));
        }
        expectError(browser.get(URL + "?q=a\0b"), 400, "VALIDATION_FAILED");
        expectError(new Browser(mvc).login(nul, "x"), 400, "VALIDATION_FAILED");
        expectError(browser.post(URL, newBody("EXPENSE", bank, null, food, "1").replace("2026-06-15", "-9999-01-01")), 400, "VALIDATION_FAILED");
        expectBalances(before, 0);
    }

    @Test
    void todayFollowsVietnamTime() throws Exception {
        clock.set(TestClock.START.plus(Duration.ofHours(14).plusMinutes(30))); // 00:30 ngày 16/06 giờ Việt Nam, vẫn là 15/06 theo UTC
        browser.post(URL, newBody("EXPENSE", bank, null, food, "1").replace("06-15", "06-16")).andExpect(status().isCreated());
    }

    @Test
    void oldTransactionOnArchivedWalletAndCategoryStaysEditable() throws Exception {
        long id = create("EXPENSE", bank, null, food, "100000");
        long other = create("EXPENSE", cash, null, food, "1000");
        money.archiveWallet(bank);
        jdbc.update("UPDATE categories SET status = 'ARCHIVED' WHERE id = ?", food);
        update(id, 0, "EXPENSE", bank, null, food, "120000").andExpect(status().isOk());
        expectError(update(other, 0, "EXPENSE", bank, null, food, "1000"), 422, "WALLET_ARCHIVED");
        expectBalances(880_000, -1000);
    }

    @Test
    void savingsWalletNeverGoesNegative() throws Exception {
        long savings = money.wallet(user, "SAVINGS", 0);
        long deposit = create("TRANSFER", bank, savings, null, "300000");
        long withdrawal = create("TRANSFER", savings, bank, null, "300000");
        expectError(browser.post(URL, newBody("EXPENSE", savings, null, food, "1")), 422, "SAVINGS_BALANCE_NEGATIVE");
        expectError(update(deposit, 0, "TRANSFER", bank, savings, null, "299999"), 422, "SAVINGS_BALANCE_NEGATIVE");
        expectError(browser.delete(URL + "/" + deposit), 422, "SAVINGS_BALANCE_NEGATIVE");

        browser.delete(URL + "/" + withdrawal).andExpect(status().isOk());
        browser.delete(URL + "/" + deposit).andExpect(status().isOk());
        expectError(browser.post(URL + "/" + withdrawal + "/restore", null), 422, "SAVINGS_BALANCE_NEGATIVE");
        assertThat(money.balance(savings)).isZero();
        expectBalances(1_000_000, 0);
    }

    @Test
    void adjustmentsHaveTheirOwnEditingRules() throws Exception {
        long id = money.adjust(user, bank, 50_000);
        update(id, 0, "ADJUSTMENT", bank, null, null, "-20000").andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value("-20000.00")).andExpect(jsonPath("$.displayTitle").value("Điều chỉnh số dư"));
        expectBalances(980_000, 0);
        expectError(update(id, 1, "INCOME", bank, null, salary, "1"), 422, "TRANSACTION_TYPE_NOT_ALLOWED");
        expectError(update(id, 1, "ADJUSTMENT", cash, null, null, "1"), 400, "VALIDATION_FAILED");
        expectError(update(create("INCOME", bank, null, salary, "1"), 0, "ADJUSTMENT", bank, null, null, "1"), 422, "TRANSACTION_TYPE_NOT_ALLOWED");

        long opening = jdbc.queryForObject("SELECT id FROM transactions WHERE wallet_id = ? AND is_opening_balance", Long.class, bank);
        expectError(update(opening, 0, "ADJUSTMENT", bank, null, null, "1"), 409, "OPENING_BALANCE_MANAGED_BY_WALLET");
        expectError(browser.delete(URL + "/" + opening), 409, "OPENING_BALANCE_MANAGED_BY_WALLET");
    }

    /** T-AUTH-5. */
    @Test
    void otherUsersDataIsInvisible() throws Exception {
        long id = create("EXPENSE", bank, null, food, "100000");
        Browser stranger = Browser.registered(mvc);
        long strangerUser = MoneyFixtures.userId(stranger);
        long own = money.wallet(strangerUser, "CASH", 0);
        long ownFood = money.category(strangerUser, "Ăn uống", "EXPENSE");
        expectError(stranger.get(URL + "/" + id), 404, "NOT_FOUND");
        expectError(stranger.put(URL + "/" + id, body("\"version\": 0", "EXPENSE", own, null, ownFood, "1")), 404, "NOT_FOUND");
        expectError(stranger.delete(URL + "/" + id), 404, "NOT_FOUND");
        expectError(stranger.post(URL + "/" + id + "/restore", null), 404, "NOT_FOUND");
        stranger.post(URL, newBody("EXPENSE", bank, null, ownFood, "1")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].field").value("walletId"));
        stranger.post(URL, newBody("TRANSFER", own, bank, null, "1")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].field").value("toWalletId"));
        stranger.post(URL, newBody("EXPENSE", own, null, food, "1")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].field").value("categoryId"));
        expectBalances(900_000, 0);
    }
}
