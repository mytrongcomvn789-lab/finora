package vn.finora.db;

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

    @Test
    void deletingAUserRemovesTheirMoneyData() {
        long wallet = wallet(userA, "CASH", "-1000");
        long category = category(userA, "EXPENSE");
        long id = expense(userA, wallet, category);
        budget(userA, category, "1000", "MONTHLY", "2026-06-01", null);
        jdbc.update("INSERT INTO ledger_entries (user_id, transaction_id, wallet_id, amount, entry_date) VALUES (?, ?, ?, -1000, '2026-06-15')",
                userA, id, wallet);
        assertThatCode(() -> jdbc.update("DELETE FROM users WHERE id = ?", userA)).doesNotThrowAnyException();
    }
}
