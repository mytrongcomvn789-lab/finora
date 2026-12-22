package vn.finora.transaction.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.error.FieldProblem;
import vn.finora.transaction.dto.TransactionInput;
import vn.finora.transaction.entity.TransactionType;

/** Quy tắc chỉ cần nhìn vào nội dung giao dịch, không cần database. */
final class TransactionRules {

    private TransactionRules() {
    }

    static void check(TransactionInput input, LocalDate today) {
        List<FieldProblem> problems = new ArrayList<>();
        boolean adjustment = input.type() == TransactionType.ADJUSTMENT;
        if (adjustment && input.amount().signum() == 0) {
            problems.add(new FieldProblem("amount", "NOT_ZERO", "Phải khác 0"));
        } else if (!adjustment && input.amount().signum() <= 0) {
            problems.add(new FieldProblem("amount", "POSITIVE", "Phải lớn hơn 0"));
        }
        checkPresence(problems, "toWalletId", input.toWalletId(), input.type() == TransactionType.TRANSFER);
        checkPresence(problems, "categoryId", input.categoryId(),
                input.type() == TransactionType.INCOME || input.type() == TransactionType.EXPENSE);
        if (!problems.isEmpty()) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "Vui lòng kiểm tra lại dữ liệu đã nhập.", problems);
        }
        if (input.walletId().equals(input.toWalletId())) {
            throw fieldError(ErrorCode.TRANSFER_SAME_WALLET, "toWalletId", "Ví đích phải khác ví nguồn");
        }
        if (input.transactionDate().isAfter(today)) {
            throw fieldError(ErrorCode.TRANSACTION_DATE_IN_FUTURE, "transactionDate", ErrorCode.TRANSACTION_DATE_IN_FUTURE.title());
        }
    }

    private static void checkPresence(List<FieldProblem> problems, String field, Long value, boolean required) {
        if (required && value == null) {
            problems.add(new FieldProblem(field, "NOT_NULL", "Không được để trống"));
        } else if (!required && value != null) {
            problems.add(new FieldProblem(field, "NOT_APPLICABLE", "Không dùng cho loại giao dịch này"));
        }
    }

    static ApiException fieldError(ErrorCode code, String field, String message) {
        return new ApiException(code, message, List.of(new FieldProblem(field, code.name(), message)));
    }
}
