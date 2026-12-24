package vn.finora.common.error;

import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;

/** Ánh xạ tên constraint trong database sang mã lỗi nghiệp vụ. Thêm constraint mới thì bổ sung ở đây. */
public final class ConstraintErrors {

    private static final Map<String, ErrorCode> BY_NAME = Map.of(
            "uq_users_email", ErrorCode.EMAIL_ALREADY_USED,
            "uq_categories_name", ErrorCode.CATEGORY_NAME_DUPLICATE,
            "ck_wallets_savings_non_negative", ErrorCode.SAVINGS_BALANCE_NEGATIVE,
            "uq_budgets_category_period", ErrorCode.BUDGET_DUPLICATE,
            "uq_budgets_total_period", ErrorCode.BUDGET_DUPLICATE,
            "uq_savings_goals_wallet", ErrorCode.SAVINGS_WALLET_ALREADY_LINKED);

    private ConstraintErrors() {
    }

    static Optional<ErrorCode> find(Throwable error) {
        return constraintName(error).map(BY_NAME::get);
    }

    /** Giá trị đúng cú pháp nhưng PostgreSQL không lưu được, tra theo SQLSTATE. Đây là lỗi của dữ liệu gửi lên, không phải của hệ thống. */
    static Optional<String> unstorableValue(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && sql.getSQLState() != null) {
                return Optional.ofNullable(switch (sql.getSQLState()) {
                    case "22021" -> "Nội dung có ký tự không hợp lệ."; // ký tự rỗng (U+0000)
                    case "22003" -> "Số tiền quá lớn, vượt mức Finora lưu được."; // cả khi số dư ví vượt mức
                    default -> null;
                });
            }
        }
        return Optional.empty();
    }

    /** Tên constraint bị vi phạm, nếu lỗi do constraint. */
    public static Optional<String> constraintName(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation && violation.getConstraintName() != null) {
                return Optional.of(violation.getConstraintName());
            }
        }
        return Optional.empty();
    }
}
