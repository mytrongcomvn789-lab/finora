package vn.finora.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;

/** Dữ liệu ví ghi thẳng vào database, và kiểm tra sổ cái độc lập với code ứng dụng. */
public final class MoneyFixtures {

    private final JdbcTemplate jdbc;

    public MoneyFixtures(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static long userId(Browser browser) throws Exception {
        return ((Number) JsonPath.read(browser.get("/api/v1/auth/me").andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    /** Ví có số dư đầu kỳ, kèm giao dịch và bút toán tương ứng. */
    public long wallet(long userId, String type, long balance) {
        long id = jdbc.queryForObject("INSERT INTO wallets (user_id, name, type, current_balance) VALUES (?, ?, ?, ?) RETURNING id",
                Long.class, userId, "Ví " + type, type, balance);
        if (balance != 0) {
            adjustment(userId, id, balance, true);
        }
        return id;
    }

    /** Ghi giao dịch ADJUSTMENT và bút toán; không đụng tới số dư ví. */
    private long adjustment(long userId, long walletId, long amount, boolean opening) {
        long id = jdbc.queryForObject("""
                INSERT INTO transactions (user_id, type, wallet_id, amount, transaction_date, is_opening_balance)
                VALUES (?, 'ADJUSTMENT', ?, ?, '2026-06-01', ?) RETURNING id""", Long.class, userId, walletId, amount, opening);
        jdbc.update("INSERT INTO ledger_entries (user_id, transaction_id, wallet_id, amount, entry_date) VALUES (?, ?, ?, ?, '2026-06-01')",
                userId, id, walletId, amount);
        return id;
    }

    public long adjust(long userId, long walletId, long amount) {
        jdbc.update("UPDATE wallets SET current_balance = current_balance + ? WHERE id = ?", amount, walletId);
        return adjustment(userId, walletId, amount, false);
    }

    public void archiveWallet(long walletId) {
        jdbc.update("UPDATE wallets SET status = 'ARCHIVED', archived_at = now() WHERE id = ?", walletId);
    }

    public long category(long userId, String name, String type) {
        return jdbc.queryForObject("SELECT id FROM categories WHERE user_id = ? AND name = ? AND type = ?", Long.class, userId, name, type);
    }

    public long balance(long walletId) {
        return jdbc.queryForObject("SELECT current_balance FROM wallets WHERE id = ?", BigDecimal.class, walletId).longValueExact();
    }

    /** Số dư, tổng bút toán và tổng tính lại từ giao dịch của từng ví phải bằng nhau. */
    public void assertReconciled(long userId) {
        List<Map<String, Object>> mismatches = jdbc.queryForList("""
                SELECT * FROM (
                    SELECT w.id, w.current_balance,
                           (SELECT COALESCE(SUM(l.amount), 0) FROM ledger_entries l WHERE l.wallet_id = w.id) AS ledger,
                           (SELECT COALESCE(SUM(CASE WHEN t.type = 'EXPENSE' OR (t.type = 'TRANSFER' AND t.wallet_id = w.id)
                                                     THEN -t.amount ELSE t.amount END), 0)
                            FROM transactions t WHERE t.deleted_at IS NULL AND w.id IN (t.wallet_id, t.to_wallet_id)) AS expected
                    FROM wallets w WHERE w.user_id = ?) x
                WHERE current_balance <> ledger OR ledger <> expected""", userId);
        assertThat(mismatches).isEmpty();
    }
}
