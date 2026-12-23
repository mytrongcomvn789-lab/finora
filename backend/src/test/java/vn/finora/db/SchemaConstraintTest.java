package vn.finora.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.user.service.UserService;

/** Lớp chặn cuối cùng ở database, không phụ thuộc code service. */
@IntegrationTest
class SchemaConstraintTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private UserService users;

    private static final String BUDGET = """
            INSERT INTO budgets (user_id, name, category_id, amount, period, start_date, end_date)
            VALUES (?, 'Thử', ?, ?::numeric, ?, ?::date, ?::date)""";

    private static final String GOAL = """
            INSERT INTO savings_goals (user_id, wallet_id, name, target_amount, start_date, target_date, status, completed_at)
            VALUES (?, ?, 'Thử', ?::numeric, ?::date, ?::date, ?, ?::timestamptz)""";

    private static final String CONTRIBUTION = """
            INSERT INTO goal_contributions (user_id, goal_id, transaction_id, direction, amount, contribution_date)
            VALUES (?, ?, ?, 'DEPOSIT', ?, '2026-06-15')""";

    private static final String RULE = """
            INSERT INTO recurring_transactions (user_id, name, type, amount, wallet_id, to_wallet_id, category_id, frequency, mode,
                                                start_date, end_date, next_run_date, status)
            VALUES (?, 'Thử', ?, ?::numeric, ?, ?, ?, 'MONTHLY', 'AUTO', '2026-06-15', ?::date, ?::date, ?)""";

    private static final String EXECUTION = """
            INSERT INTO recurring_execution_logs (user_id, recurring_transaction_id, scheduled_date, status, amount, transaction_id)
            VALUES (?, ?, ?::date, ?, 1000, ?)""";

    private long userA;
    private long userB;

    @BeforeEach
    void createUsers() {
        userA = users.create("A", Browser.newEmail(), "hash").getId();
        userB = users.create("B", Browser.newEmail(), "hash").getId();
    }

    private long wallet(long userId, String type, String balance) {
        return jdbc.queryForObject("INSERT INTO wallets (user_id, name, type, current_balance) VALUES (?, 'Ví', ?, ?::numeric) RETURNING id",
                Long.class, userId, type, balance);
    }

    private void rejects(String constraint, String sql, Object... args) {
        assertThatThrownBy(() -> jdbc.update(sql, args)).isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining(constraint);
    }

    @Test
    void preferencesCannotPointToAnotherUsersWallet() {
        String sql = "UPDATE user_preferences SET default_wallet_id = ? WHERE user_id = ?";
        assertThatCode(() -> jdbc.update(sql, wallet(userA, "CASH", "0"), userA)).doesNotThrowAnyException();
        rejects("fk_user_preferences_default_wallet", sql, wallet(userB, "CASH", "0"), userA);
    }

    @Test
    void savingsWalletCannotBeNegativeButOthersCan() {
        assertThatCode(() -> wallet(userA, "BANK", "-5000")).doesNotThrowAnyException();
        long savings = wallet(userA, "SAVINGS", "0");
        rejects("ck_wallets_savings_non_negative", "UPDATE wallets SET current_balance = -1 WHERE id = ?", savings);
        rejects("ck_wallets_balance_whole", "UPDATE wallets SET current_balance = 0.5 WHERE id = ?", savings);
    }

    @Test
    void categoryNameIsUniquePerUserAndTypeIgnoringCase() {
        String sql = "INSERT INTO categories (user_id, name, type, icon, color) VALUES (?, ?, ?, 'car', '#000000')";
        rejects("uq_categories_name", sql, userA, "ĂN UỐNG", "EXPENSE");
        assertThatCode(() -> jdbc.update(sql, userA, "Ăn uống", "INCOME")).doesNotThrowAnyException();
    }

    @Test
    void systemCategoryCannotBeArchived() {
        rejects("ck_categories_system_active", "UPDATE categories SET status = 'ARCHIVED' WHERE user_id = ? AND system_key = 'OTHER_EXPENSE'", userA);
    }

    @Test
    void emailMustBeLowercase() {
        rejects("ck_users_email_lowercase", "UPDATE users SET email = 'A@example.com' WHERE id = ?", userA);
    }

    private long expense(long userId, long walletId, long categoryId) {
        return jdbc.queryForObject("""
                INSERT INTO transactions (user_id, type, wallet_id, category_id, amount, transaction_date)
                VALUES (?, 'EXPENSE', ?, ?, 1000, '2026-06-15') RETURNING id""", Long.class, userId, walletId, categoryId);
    }

    private long category(long userId, String type) {
        return jdbc.queryForObject("INSERT INTO categories (user_id, name, type, icon, color) VALUES (?, 'Thử', ?, 'car', '#000000') RETURNING id",
                Long.class, userId, type);
    }

    @Test
    void transactionCannotUseAnotherUsersWalletOrMismatchedCategory() {
        long wallet = wallet(userA, "CASH", "0");
        long id = expense(userA, wallet, category(userA, "EXPENSE"));
        rejects("fk_transactions_wallet", "UPDATE transactions SET wallet_id = ? WHERE id = ?", wallet(userB, "CASH", "0"), id);
        rejects("fk_transactions_category", "UPDATE transactions SET category_id = ? WHERE id = ?", category(userA, "INCOME"), id);
        rejects("fk_transactions_category", "UPDATE transactions SET category_id = ? WHERE id = ?", category(userB, "EXPENSE"), id);
        rejects("ck_transactions_shape", "UPDATE transactions SET amount = -1 WHERE id = ?", id);
        rejects("ck_transactions_shape", "UPDATE transactions SET category_id = NULL WHERE id = ?", id);
        rejects("fk_transactions_wallet", "DELETE FROM wallets WHERE id = ?", wallet);
    }

    private int budget(long userId, Long categoryId, String amount, String period, String start, String end) {
        return jdbc.update(BUDGET, userId, categoryId, amount, period, start, end);
    }

    @Test
    void budgetRulesHoldInTheDatabase() {
        long category = category(userA, "EXPENSE");
        budget(userA, category, "1000", "MONTHLY", "2026-06-01", null);
        budget(userA, null, "1000", "MONTHLY", "2026-06-01", null);
        assertThatCode(() -> budget(userB, null, "1000", "MONTHLY", "2026-06-01", null)).doesNotThrowAnyException();
        rejects("uq_budgets_category_period", BUDGET, userA, category, "1", "MONTHLY", "2027-06-01", null);
        rejects("uq_budgets_total_period", BUDGET, userA, null, "1", "MONTHLY", "2027-06-01", null);
        rejects("fk_budgets_category", BUDGET, userB, category, "1", "MONTHLY", "2026-06-01", null);
        rejects("fk_budgets_category", "DELETE FROM categories WHERE id = ?", category);
        rejects("ck_budgets_amount", BUDGET, userA, null, "0", "WEEKLY", "2026-06-01", null);
        rejects("ck_budgets_amount", BUDGET, userA, null, "0.5", "WEEKLY", "2026-06-01", null);
        rejects("ck_budgets_custom_end", BUDGET, userA, null, "1", "CUSTOM", "2026-06-01", null);
        rejects("ck_budgets_dates", BUDGET, userA, null, "1", "WEEKLY", "2026-06-01", "2026-05-31");
    }

    private long count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE user_id = ?", Long.class, userA);
    }

    private long goal(long userId, long walletId) {
        return jdbc.queryForObject(GOAL + " RETURNING id", Long.class, userId, walletId, "1000", "2026-06-01", null, "IN_PROGRESS", null);
    }

    @Test
    void savingsGoalRulesHoldInTheDatabase() {
        long wallet = wallet(userA, "SAVINGS", "0");
        long free = wallet(userA, "SAVINGS", "0");
        long goal = goal(userA, wallet);
        rejects("uq_savings_goals_wallet", GOAL, userA, wallet, "1", "2026-06-01", null, "IN_PROGRESS", null);
        rejects("fk_savings_goals_wallet", GOAL, userB, free, "1", "2026-06-01", null, "IN_PROGRESS", null);
        rejects("fk_savings_goals_wallet", "DELETE FROM wallets WHERE id = ?", wallet);
        rejects("ck_savings_goals_target_amount", GOAL, userA, free, "0", "2026-06-01", null, "IN_PROGRESS", null);
        rejects("ck_savings_goals_target_amount", GOAL, userA, free, "0.5", "2026-06-01", null, "IN_PROGRESS", null);
        rejects("ck_savings_goals_dates", GOAL, userA, free, "1", "2026-06-01", "2026-05-31", "IN_PROGRESS", null);
        rejects("ck_savings_goals_completed_at", GOAL, userA, free, "1", "2026-06-01", null, "COMPLETED", null);
        rejects("ck_savings_goals_completed_at", GOAL, userA, free, "1", "2026-06-01", null, "CANCELLED", "2026-06-15");

        long id = expense(userA, wallet(userA, "CASH", "0"), category(userA, "EXPENSE"));
        rejects("fk_goal_contributions_goal", CONTRIBUTION, userB, goal, id, 1);
        rejects("fk_goal_contributions_transaction", CONTRIBUTION, userA, goal,
                expense(userB, wallet(userB, "CASH", "0"), category(userB, "EXPENSE")), 1);
        rejects("ck_goal_contributions_amount", CONTRIBUTION, userA, goal, id, 0);
        assertThatCode(() -> jdbc.update(CONTRIBUTION, userA, goal, id, 1)).doesNotThrowAnyException();
        rejects("uq_goal_contributions_transaction_goal", CONTRIBUTION, userA, goal, id, 1);

        // Job dọn dẹp xoá hẳn giao dịch thì bản ghi góp mất theo; xoá mục tiêu thì giao dịch vẫn còn
        jdbc.update("DELETE FROM transactions WHERE id = ?", id);
        assertThat(count("goal_contributions")).isZero();
        long kept = expense(userA, wallet, jdbc.queryForObject(
                "SELECT MIN(id) FROM categories WHERE user_id = ? AND type = 'EXPENSE'", Long.class, userA));
        jdbc.update(CONTRIBUTION, userA, goal, kept, 1);
        jdbc.update("DELETE FROM savings_goals WHERE id = ?", goal);
        assertThat(count("goal_contributions")).isZero();
        assertThat(count("transactions")).isEqualTo(1);
    }

    private long rule(long userId, long walletId, long categoryId) {
        return jdbc.queryForObject(RULE + " RETURNING id", Long.class, userId, "EXPENSE", "1000", walletId, null, categoryId, null, "2026-06-15", "ACTIVE");
    }

    @Test
    void recurringRulesHoldInTheDatabase() {
        long wallet = wallet(userA, "CASH", "0");
        long other = wallet(userA, "BANK", "0");
        long category = category(userA, "EXPENSE");
        long rule = rule(userA, wallet, category);
        String next = "2026-06-15";
        rejects("fk_recurring_wallet", RULE, userB, "EXPENSE", "1", wallet, null, category(userB, "EXPENSE"), null, next, "ACTIVE");
        rejects("fk_recurring_to_wallet", RULE, userA, "TRANSFER", "1", wallet, wallet(userB, "CASH", "0"), null, null, next, "ACTIVE");
        rejects("fk_recurring_category", RULE, userA, "INCOME", "1", wallet, null, category, null, next, "ACTIVE");
        rejects("ck_recurring_shape", RULE, userA, "EXPENSE", "1", wallet, null, null, null, next, "ACTIVE");
        rejects("ck_recurring_shape", RULE, userA, "TRANSFER", "1", wallet, wallet, null, null, next, "ACTIVE");
        rejects("ck_recurring_amount", RULE, userA, "TRANSFER", "0.5", wallet, other, null, null, next, "ACTIVE");
        rejects("ck_recurring_dates", RULE, userA, "TRANSFER", "1", wallet, other, null, "2026-06-14", next, "ACTIVE");
        rejects("ck_recurring_next_run", RULE, userA, "TRANSFER", "1", wallet, other, null, null, null, "ACTIVE");
        rejects("ck_recurring_next_run", RULE, userA, "TRANSFER", "1", wallet, other, null, null, next, "ENDED");
        rejects("fk_recurring_wallet", "DELETE FROM wallets WHERE id = ?", wallet);
        rejects("fk_recurring_category", "DELETE FROM categories WHERE id = ?", category);

        long id = expense(userA, wallet, category);
        jdbc.update("UPDATE transactions SET recurring_transaction_id = ? WHERE id = ?", rule, id);
        jdbc.update(EXECUTION, userA, rule, "2026-06-15", "COMPLETED", id);
        rejects("uq_execution_rule_date", EXECUTION, userA, rule, "2026-06-15", "SKIPPED", null);
        rejects("fk_execution_rule", EXECUTION, userB, rule, "2026-07-15", "SKIPPED", null);
        rejects("ck_execution_failure", EXECUTION, userA, rule, "2026-07-15", "FAILED", null);
        rejects("ck_execution_expiry", EXECUTION, userA, rule, "2026-07-15", "PENDING_CONFIRMATION", null);

        // Job dọn dẹp xoá hẳn giao dịch thì kỳ vẫn còn, nên không bao giờ được tạo lại
        jdbc.update("DELETE FROM transactions WHERE id = ?", id);
        assertThat(count("recurring_execution_logs")).isEqualTo(1);
        // Xoá quy tắc thì mất lịch sử nhưng giữ giao dịch
        long kept = expense(userA, wallet, category);
        jdbc.update("UPDATE transactions SET recurring_transaction_id = ? WHERE id = ?", rule, kept);
        jdbc.update("DELETE FROM recurring_transactions WHERE id = ?", rule);
        assertThat(count("recurring_execution_logs")).isZero();
        assertThat(jdbc.queryForObject("SELECT recurring_transaction_id FROM transactions WHERE id = ?", Long.class, kept)).isNull();
    }

    @Test
    void deletingAUserRemovesTheirMoneyData() {
        long wallet = wallet(userA, "CASH", "-1000");
        long category = category(userA, "EXPENSE");
        long id = expense(userA, wallet, category);
        budget(userA, category, "1000", "MONTHLY", "2026-06-01", null);
        jdbc.update("INSERT INTO ledger_entries (user_id, transaction_id, wallet_id, amount, entry_date) VALUES (?, ?, ?, -1000, '2026-06-15')",
                userA, id, wallet);
        jdbc.update(CONTRIBUTION, userA, goal(userA, wallet(userA, "SAVINGS", "0")), id, 1000);
        long rule = rule(userA, wallet, category);
        jdbc.update("UPDATE transactions SET recurring_transaction_id = ? WHERE id = ?", rule, id);
        jdbc.update(EXECUTION, userA, rule, "2026-06-15", "COMPLETED", id);
        jdbc.update("INSERT INTO notifications (user_id, type, title, body) VALUES (?, 'GOAL_COMPLETED', 'a', 'b')", userA);
        assertThatCode(() -> jdbc.update("DELETE FROM users WHERE id = ?", userA)).doesNotThrowAnyException();
    }
}
