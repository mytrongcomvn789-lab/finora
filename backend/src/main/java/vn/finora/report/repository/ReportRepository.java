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

    record CategoryTotal(Long categoryId, String name, String icon, String color, BigDecimal total) {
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

    @Query("""
            SELECT new vn.finora.report.repository.ReportRepository$TypeTotal(t.type, SUM(t.amount))
            FROM Transaction t
            WHERE t.userId = :userId AND t.type IN (INCOME, EXPENSE) AND t.transactionDate BETWEEN :from AND :to
            GROUP BY t.type""")
    List<TypeTotal> sumByType(Long userId, LocalDate from, LocalDate to);

    @Query("""
            SELECT new vn.finora.report.repository.ReportRepository$CategoryTotal(c.id, c.name, c.icon, c.color, SUM(t.amount))
            FROM Transaction t JOIN Category c ON c.id = t.categoryId AND c.userId = t.userId
            WHERE t.userId = :userId AND t.type = :type AND t.transactionDate BETWEEN :from AND :to
            GROUP BY c.id, c.name, c.icon, c.color
            ORDER BY SUM(t.amount) DESC, c.id""")
    List<CategoryTotal> sumByCategory(Long userId, TransactionType type, LocalDate from, LocalDate to);

    /** Chỉ trả các mốc có giao dịch. {@code unit} phải lấy từ enum, không lấy từ request. */
    @Query(nativeQuery = true, value = """
            SELECT CAST(date_trunc(:unit, CAST(transaction_date AS timestamp)) AS date) AS bucket,
                   COALESCE(SUM(amount) FILTER (WHERE type = 'INCOME'), 0) AS income,
                   COALESCE(SUM(amount) FILTER (WHERE type = 'EXPENSE'), 0) AS expense
            FROM transactions
            WHERE user_id = :userId AND deleted_at IS NULL AND type IN ('INCOME', 'EXPENSE')
              AND transaction_date BETWEEN :from AND :to
            GROUP BY 1""")
    List<BucketTotal> sumByBucket(Long userId, String unit, LocalDate from, LocalDate to);

    /**
     * Tổng chi của từng phạm vi, theo đúng thứ tự truyền vào. Ba mảng cùng độ dài; danh mục null là mọi danh mục. Tính riêng
     * từng phạm vi vì các ngân sách có kỳ khác nhau, có thể chồng lên nhau.
     */
    @Query(nativeQuery = true, value = """
            SELECT COALESCE(SUM(t.amount), 0)
            FROM unnest(CAST(:categoryIds AS bigint[]), CAST(:froms AS date[]), CAST(:tos AS date[]))
                 WITH ORDINALITY AS s (category_id, from_date, to_date, position)
            LEFT JOIN transactions t ON t.user_id = :userId AND t.deleted_at IS NULL AND t.type = 'EXPENSE'
                 AND t.transaction_date BETWEEN s.from_date AND s.to_date
                 AND (s.category_id IS NULL OR t.category_id = s.category_id)
            GROUP BY s.position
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
}
