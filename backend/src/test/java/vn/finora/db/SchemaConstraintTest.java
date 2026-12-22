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
}
