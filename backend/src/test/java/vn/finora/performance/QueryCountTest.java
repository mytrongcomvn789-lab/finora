package vn.finora.performance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManagerFactory;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.support.MoneyFixtures;
import vn.finora.support.MutableClock;
import vn.finora.support.TestClock;

/** Số câu SQL của mỗi API đọc không được tăng theo số dòng trả về (lỗi N+1). */
@IntegrationTest
class QueryCountTest {

    private static final String PERIOD = "from=2026-01-01&to=2026-12-31";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private MutableClock clock;
    @Autowired
    private EntityManagerFactory entityManagers;

    private Statistics statistics;
    private Browser browser;
    private long user;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        browser = Browser.registered(mvc);
        user = MoneyFixtures.userId(browser);
        statistics = entityManagers.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
    }

    @AfterEach
    void tearDown() {
        statistics.setStatisticsEnabled(false);
    }

    private long insert(String sql, Object... args) {
        return jdbc.queryForObject(sql + " RETURNING id", Long.class, args);
    }

    /** Mỗi lượt thêm một dòng cho mọi danh sách, mỗi dòng trỏ tới ví và danh mục riêng. Mọi thứ nằm trong một ngân sách, mục tiêu và quy tắc chung. */
    private void addRows(int from, int to) {
        MoneyFixtures money = new MoneyFixtures(jdbc);
        for (int i = from; i < to; i++) {
            long wallet = money.wallet(user, "BANK", 1_000_000);
            long savings = money.wallet(user, "SAVINGS", 1_000_000);
            long category = insert("INSERT INTO categories (user_id, name, type, icon, color) VALUES (?, ?, 'EXPENSE', 'coffee', '#A1B2C3')",
                    user, "Danh mục " + i);
            insert("""
                    INSERT INTO transactions (user_id, type, wallet_id, category_id, amount, transaction_date)
                    VALUES (?, 'EXPENSE', ?, ?, 1000, '2026-06-10')""", user, wallet, category);
            insert("INSERT INTO budgets (user_id, name, category_id, amount, period, start_date) VALUES (?, ?, ?, 5000, 'MONTHLY', '2026-01-01')",
                    user, "Ngân sách " + i, category);
            long goal = insert("INSERT INTO savings_goals (user_id, wallet_id, name, target_amount, start_date) VALUES (?, ?, ?, 9000000, '2026-01-01')",
                    user, savings, "Mục tiêu " + i);
            long rule = insert("""
                    INSERT INTO recurring_transactions (user_id, name, type, amount, wallet_id, category_id, frequency, mode, start_date, next_run_date)
                    VALUES (?, ?, 'EXPENSE', 1000, ?, ?, 'MONTHLY', 'AUTO', '2026-01-01', '2026-12-31')""", user, "Định kỳ " + i, wallet, category);
            long firstGoal = jdbc.queryForObject("SELECT min(id) FROM savings_goals WHERE user_id = ?", Long.class, user);
            long firstRule = jdbc.queryForObject("SELECT min(id) FROM recurring_transactions WHERE user_id = ?", Long.class, user);
            long firstSavings = jdbc.queryForObject("SELECT wallet_id FROM savings_goals WHERE id = ?", Long.class, firstGoal);
            long firstWallet = jdbc.queryForObject("SELECT min(id) FROM wallets WHERE user_id = ?", Long.class, user);
            long deposit = insert("""
                    INSERT INTO transactions (user_id, type, wallet_id, to_wallet_id, amount, transaction_date)
                    VALUES (?, 'TRANSFER', ?, ?, 1000, '2026-06-11')""", user, wallet, firstSavings);
            insert("""
                    INSERT INTO goal_contributions (user_id, goal_id, transaction_id, direction, amount, contribution_date)
                    VALUES (?, ?, ?, 'DEPOSIT', 1000, '2026-06-11')""", user, firstGoal, deposit);
            insert("INSERT INTO ledger_entries (user_id, transaction_id, wallet_id, amount, entry_date) VALUES (?, ?, ?, 1000, '2026-06-11')",
                    user, deposit, firstWallet);
            insert("""
                    INSERT INTO recurring_execution_logs (user_id, recurring_transaction_id, scheduled_date, status, amount, processed_at)
                    VALUES (?, ?, DATE '2026-01-01' + ?, 'SKIPPED', 1000, now())""", user, firstRule, i);
            insert("INSERT INTO notifications (user_id, type, title, body) VALUES (?, 'BUDGET_EXCEEDED', ?, 'Nội dung')", user, "Thông báo " + i);
            assertThat(rule).isGreaterThanOrEqualTo(firstRule);
        }
    }

    private long statementsOf(String path) throws Exception {
        long fewest = Long.MAX_VALUE;
        // Lấy lần ít nhất, vì tác vụ nền của test khác có thể chạy xen vào
        for (int i = 0; i < 3; i++) {
            statistics.clear();
            browser.get(path).andExpect(status().isOk());
            fewest = Math.min(fewest, statistics.getPrepareStatementCount());
        }
        return fewest;
    }

    private Map<String, Long> measure() throws Exception {
        long wallet = jdbc.queryForObject("SELECT min(id) FROM wallets WHERE user_id = ?", Long.class, user);
        long budget = jdbc.queryForObject("SELECT min(id) FROM budgets WHERE user_id = ?", Long.class, user);
        long goal = jdbc.queryForObject("SELECT min(id) FROM savings_goals WHERE user_id = ?", Long.class, user);
        long rule = jdbc.queryForObject("SELECT min(id) FROM recurring_transactions WHERE user_id = ?", Long.class, user);
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String path : new String[] {
                "/transactions?size=100", "/wallets", "/categories?status=ALL", "/budgets", "/budgets/" + budget + "?periods=12",
                "/savings-goals", "/savings-goals/" + goal + "/contributions", "/recurring-transactions",
                "/recurring-transactions/" + rule + "/executions", "/notifications", "/reports/overview",
                "/reports/income-expense?" + PERIOD, "/reports/category?categoryType=EXPENSE&" + PERIOD, "/reports/cash-flow?" + PERIOD,
                "/reports/wallet?walletId=" + wallet + "&" + PERIOD}) {
            counts.put(path, statementsOf("/api/v1" + path));
        }
        return counts;
    }

    @Test
    void statementCountDoesNotGrowWithTheNumberOfRows() throws Exception {
        addRows(0, 2);
        Map<String, Long> few = measure();
        addRows(2, 12);
        assertThat(measure()).isEqualTo(few);
        assertThat(few.values()).allSatisfy(count -> assertThat(count).isBetween(1L, 15L));
    }
}
