package vn.finora.report.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import vn.finora.transaction.entity.Transaction;
import vn.finora.transaction.entity.TransactionType;

/** Truy vấn tổng hợp cho báo cáo. Truy vấn native không tự bỏ giao dịch đã xoá mềm nên phải lọc {@code deleted_at}. */
public interface ReportRepository extends Repository<Transaction, Long> {

    record TypeTotal(TransactionType type, BigDecimal total) {
    }

    interface CategoryTotal {

        Long getId();

        String getName();

        String getIcon();

        String getColor();

        String getStatus();

        BigDecimal getTotal();

        long getCount();
    }

    interface BucketTotal {

        LocalDate getBucket();

        BigDecimal getIncome();

        BigDecimal getExpense();
    }

    interface DayTotal {

        LocalDate getDay();

        BigDecimal getAmount();
    }

    interface MovementTotal {

        String getType();

        BigDecimal getNet();

        BigDecimal getIncoming();

        BigDecimal getOutgoing();

        long getCount();
    }

    interface WalletEntry {

        Long getId();

        LocalDate getDay();

        BigDecimal getAmount();

        BigDecimal getBalance();
    }

    @Query("""
            SELECT new vn.finora.report.repository.ReportRepository$TypeTotal(t.type, SUM(t.amount))
            FROM Transaction t
            WHERE t.userId = :userId AND t.type IN (INCOME, EXPENSE) AND t.transactionDate BETWEEN :from AND :to
            GROUP BY t.type""")
    List<TypeTotal> sumByType(Long userId, LocalDate from, LocalDate to);

    /** Mảng ví và danh mục rỗng nghĩa là không lọc. */
    @Query(nativeQuery = true, value = """
            SELECT c.id, c.name, c.icon, c.color, c.status, t.total, t.count
            FROM (
                SELECT category_id, SUM(amount) AS total, COUNT(*) AS count
                FROM transactions
                WHERE user_id = :userId AND deleted_at IS NULL AND type = :type AND transaction_date BETWEEN :from AND :to
                  AND (cardinality(CAST(:walletIds AS bigint[])) = 0 OR wallet_id = ANY(CAST(:walletIds AS bigint[])))
                  AND (cardinality(CAST(:categoryIds AS bigint[])) = 0 OR category_id = ANY(CAST(:categoryIds AS bigint[])))
                GROUP BY category_id) t
            JOIN categories c ON c.id = t.category_id AND c.user_id = :userId
            ORDER BY t.total DESC, c.id""")
    List<CategoryTotal> sumByCategory(Long userId, String type, LocalDate from, LocalDate to, Long[] walletIds, Long[] categoryIds);

    /**
     * Chỉ trả các mốc có giao dịch. {@code unit} phải lấy từ enum, không lấy từ request. Mảng ví và danh mục rỗng nghĩa là
     * không lọc; {@code types} thì phải có.
     */
    @Query(nativeQuery = true, value = """
            SELECT CAST(date_trunc(:unit, CAST(transaction_date AS timestamp)) AS date) AS bucket,
                   COALESCE(SUM(amount) FILTER (WHERE type = 'INCOME'), 0) AS income,
                   COALESCE(SUM(amount) FILTER (WHERE type = 'EXPENSE'), 0) AS expense
            FROM transactions
            WHERE user_id = :userId AND deleted_at IS NULL AND type IN ('INCOME', 'EXPENSE')
              AND type = ANY(CAST(:types AS varchar[])) AND transaction_date BETWEEN :from AND :to
              AND (cardinality(CAST(:walletIds AS bigint[])) = 0 OR wallet_id = ANY(CAST(:walletIds AS bigint[])))
              AND (cardinality(CAST(:categoryIds AS bigint[])) = 0 OR category_id = ANY(CAST(:categoryIds AS bigint[])))
            GROUP BY 1""")
    List<BucketTotal> sumByBucket(Long userId, String unit, LocalDate from, LocalDate to, String[] types, Long[] walletIds, Long[] categoryIds);

    /**
     * Tổng chi của từng phạm vi, theo đúng thứ tự truyền vào. Ba mảng cùng độ dài; danh mục null là mọi danh mục. Tính riêng
     * từng phạm vi vì các ngân sách có kỳ khác nhau, có thể chồng lên nhau. Dùng truy vấn con chứ không JOIN: với JOIN,
     * PostgreSQL có lúc đọc mọi khoản chi của người dùng thay vì chỉ đọc trong từng kỳ.
     */
    @Query(nativeQuery = true, value = """
            SELECT COALESCE((SELECT SUM(t.amount)
                             FROM transactions t
                             WHERE t.user_id = :userId AND t.deleted_at IS NULL AND t.type = 'EXPENSE'
                               AND t.transaction_date BETWEEN s.from_date AND s.to_date
                               AND (s.category_id IS NULL OR t.category_id = s.category_id)), 0)
            FROM unnest(CAST(:categoryIds AS bigint[]), CAST(:froms AS date[]), CAST(:tos AS date[]))
                 WITH ORDINALITY AS s (category_id, from_date, to_date, position)
            ORDER BY s.position""")
    List<BigDecimal> sumExpenses(Long userId, Long[] categoryIds, LocalDate[] froms, LocalDate[] tos);

    /**
     * Tổng bút toán theo ngày của một ví. Mọi bút toán tới hết {@code before} gộp vào đúng ngày đó, để số dư đầu kỳ và biến động
     * luôn lấy từ cùng một thời điểm. Giao dịch đã xoá không còn bút toán.
     */
    @Query(nativeQuery = true, value = """
            SELECT GREATEST(entry_date, CAST(:before AS date)) AS day, SUM(amount) AS amount
            FROM ledger_entries
            WHERE user_id = :userId AND wallet_id = :walletId AND entry_date <= :to
            GROUP BY 1""")
    List<DayTotal> sumWalletByDay(Long userId, Long walletId, LocalDate before, LocalDate to);

    /** Tổng vào, tổng ra và số bút toán của một ví theo loại giao dịch. */
    @Query(nativeQuery = true, value = """
            SELECT t.type, SUM(l.amount) AS net, COUNT(*) AS count,
                   COALESCE(SUM(l.amount) FILTER (WHERE l.amount > 0), 0) AS incoming,
                   COALESCE(-SUM(l.amount) FILTER (WHERE l.amount < 0), 0) AS outgoing
            FROM ledger_entries l JOIN transactions t ON t.id = l.transaction_id AND t.user_id = l.user_id
            WHERE l.user_id = :userId AND l.wallet_id = :walletId AND l.entry_date BETWEEN :from AND :to
            GROUP BY t.type""")
    List<MovementTotal> sumWalletByType(Long userId, Long walletId, LocalDate from, LocalDate to);

    /**
     * Từng bút toán của ví từ cũ tới mới, kèm số dư ngay sau đó. Trong một ngày xếp theo id giao dịch, vì id bút toán đổi mỗi
     * khi sửa giao dịch.
     */
    @Query(nativeQuery = true, value = """
            SELECT id, day, amount, balance
            FROM (
                SELECT transaction_id AS id, entry_date AS day, amount,
                       SUM(amount) OVER (ORDER BY entry_date, transaction_id) AS balance
                FROM ledger_entries
                WHERE user_id = :userId AND wallet_id = :walletId AND entry_date <= :to) entries
            WHERE day >= :from
            ORDER BY day, id
            LIMIT :limit OFFSET :offset""")
    List<WalletEntry> findWalletEntries(Long userId, Long walletId, LocalDate from, LocalDate to, int limit, long offset);
}
