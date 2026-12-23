package vn.finora.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import vn.finora.ledger.service.ReconciliationJob;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.support.MoneyFixtures;
import vn.finora.support.MutableClock;
import vn.finora.support.TestClock;
import vn.finora.transaction.service.PurgeDeletedTransactionsJob;

@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class DailyJobsTest {

    private static final String URL = "/api/v1/transactions/";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    @Autowired
    private TransactionTemplate inTransaction;

    @Autowired
    private PurgeDeletedTransactionsJob purge;

    @Autowired
    private ReconciliationJob reconciliation;

    private MoneyFixtures money;
    private Browser browser;
    private long user;
    private long wallet;
    private long food;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        money = new MoneyFixtures(jdbc);
        browser = Browser.registered(mvc);
        user = MoneyFixtures.userId(browser);
        wallet = money.wallet(user, "CASH", 1_000_000);
        food = money.category(user, "Ăn uống", "EXPENSE");
    }

    @AfterEach
    void restoreClock() {
        clock.set(TestClock.START);
        money.assertReconciled(user);
    }

    private long spend() throws Exception {
        String json = """
                {"clientRequestId": "%s", "type": "EXPENSE", "walletId": %d, "categoryId": %d, "amount": "50000", "transactionDate": "2026-06-15"}"""
                .formatted(UUID.randomUUID(), wallet, food);
        String created = browser.post("/api/v1/transactions", json).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(created, "$.id")).longValue();
    }

    private int stored(long id) {
        return jdbc.queryForObject("SELECT count(*) FROM transactions WHERE id = ?", Integer.class, id);
    }

    @Test
    void purgesOnlyTransactionsDeletedMoreThanThirtyDaysAgo() throws Exception {
        long kept = spend();
        long old = spend();
        browser.delete(URL + old).andExpect(status().isOk());
        clock.advance(Duration.ofSeconds(1));
        long recent = spend();
        browser.delete(URL + recent).andExpect(status().isOk());

        clock.set(TestClock.START.plus(Duration.ofDays(30)));
        purge.run();
        assertThat(stored(old)).as("đúng 30 ngày thì chưa xoá").isOne();

        clock.advance(Duration.ofSeconds(1));
        purge.run();
        assertThat(stored(old)).isZero();
        browser.post(URL + old + "/restore", "{}").andExpect(status().isNotFound());
        browser.post(URL + recent + "/restore", "{}").andExpect(status().isOk());
        browser.get(URL + kept).andExpect(status().isOk()).andExpect(jsonPath("$.amount").value("50000.00"));
        assertThat(money.balance(wallet)).isEqualTo(900_000);

        purge.run(); // chạy lặp không ảnh hưởng gì
        assertThat(money.balance(wallet)).isEqualTo(900_000);
    }

    @Test
    void purgesMoreThanOneBatch() {
        jdbc.update("""
                INSERT INTO transactions (user_id, type, wallet_id, category_id, amount, transaction_date, deleted_at)
                SELECT ?, 'EXPENSE', ?, ?, 1000, '2026-01-01', '2026-01-02T00:00:00Z' FROM generate_series(1, 1001)""", user, wallet, food);
        purge.run();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM transactions WHERE user_id = ? AND deleted_at IS NOT NULL", Integer.class, user)).isZero();
    }

    @Test
    void skipsTransactionsBeingRestored() throws Exception {
        long id = spend();
        browser.delete(URL + id).andExpect(status().isOk());
        clock.advance(Duration.ofDays(31));
        inTransaction.executeWithoutResult(status -> {
            jdbc.queryForObject("SELECT id FROM transactions WHERE id = ? FOR UPDATE", Long.class, id);
            // Luồng khác để job dùng transaction riêng, không chờ khoá của transaction này
            Thread job = Thread.ofPlatform().start(purge::run);
            try {
                assertThat(job.join(Duration.ofSeconds(10))).as("job không được chờ khoá").isTrue();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        });
        assertThat(stored(id)).isOne();
    }

    @Test
    void reconciliationReportsMismatchedWalletsWithoutChangingThem(CapturedOutput output) {
        long healthy = money.wallet(user, "BANK", 0); // chưa có bút toán nào
        reconciliation.run();
        assertThat(output.getAll()).doesNotContain("walletId=" + wallet).doesNotContain("walletId=" + healthy);

        jdbc.update("UPDATE wallets SET current_balance = current_balance + 7 WHERE id = ?", wallet);
        try {
            reconciliation.run();
            assertThat(output.getAll()).containsPattern("ERROR.*Số dư lệch với sổ cái: walletId=" + wallet + "\\b")
                    .doesNotContain("walletId=" + healthy).doesNotContain("1000007");
            assertThat(money.balance(wallet)).isEqualTo(1_000_007);
        } finally {
            jdbc.update("UPDATE wallets SET current_balance = current_balance - 7 WHERE id = ?", wallet);
        }
    }
}
