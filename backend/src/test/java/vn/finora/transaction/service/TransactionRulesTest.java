package vn.finora.transaction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static vn.finora.transaction.entity.TransactionType.ADJUSTMENT;
import static vn.finora.transaction.entity.TransactionType.EXPENSE;
import static vn.finora.transaction.entity.TransactionType.INCOME;
import static vn.finora.transaction.entity.TransactionType.TRANSFER;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.FieldProblem;
import vn.finora.ledger.service.Posting;
import vn.finora.transaction.dto.TransactionInput;
import vn.finora.transaction.entity.TransactionType;

class TransactionRulesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    private static TransactionInput input(TransactionType type, Long to, Long category, String amount, LocalDate date) {
        return new TransactionInput(type, 1L, to, category, new BigDecimal(amount), null, null, date);
    }

    @Test
    void eachTypeProducesSignedPostings() {
        BigDecimal amount = new BigDecimal("500.00");
        assertThat(TransactionSnapshot.of(input(INCOME, null, 9L, "500.00", TODAY)).postings()).containsExactly(new Posting(1L, amount));
        assertThat(TransactionSnapshot.of(input(EXPENSE, null, 9L, "500.00", TODAY)).postings())
                .containsExactly(new Posting(1L, amount.negate()));
        assertThat(TransactionSnapshot.of(input(TRANSFER, 2L, null, "500.00", TODAY)).postings())
                .containsExactly(new Posting(1L, amount.negate()), new Posting(2L, amount));
        assertThat(TransactionSnapshot.of(input(ADJUSTMENT, null, null, "-500.00", TODAY)).postings())
                .containsExactly(new Posting(1L, amount.negate()));
    }

    @Test
    void validInputsPass() {
        assertThatCode(() -> {
            TransactionRules.check(input(INCOME, null, 9L, "1", TODAY), TODAY);
            TransactionRules.check(input(TRANSFER, 2L, null, "1", TODAY.minusYears(3)), TODAY);
            TransactionRules.check(input(ADJUSTMENT, null, null, "-1", TODAY), TODAY);
        }).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({
            "EXPENSE, , 9, 0, 0, VALIDATION_FAILED, amount",
            "EXPENSE, , 9, -5, 0, VALIDATION_FAILED, amount",
            "ADJUSTMENT, , , 0, 0, VALIDATION_FAILED, amount",
            "EXPENSE, , , 5, 0, VALIDATION_FAILED, categoryId",
            "INCOME, 2, 9, 5, 0, VALIDATION_FAILED, toWalletId",
            "TRANSFER, , , 5, 0, VALIDATION_FAILED, toWalletId",
            "TRANSFER, 2, 9, 5, 0, VALIDATION_FAILED, categoryId",
            "TRANSFER, 1, , 5, 0, TRANSFER_SAME_WALLET, toWalletId",
            "INCOME, , 9, 5, 1, TRANSACTION_DATE_IN_FUTURE, transactionDate"})
    void invalidInputsNameTheField(TransactionType type, Long to, Long category, String amount, int daysAhead, String code, String field) {
        ApiException error = catchThrowableOfType(ApiException.class,
                () -> TransactionRules.check(input(type, to, category, amount, TODAY.plusDays(daysAhead)), TODAY));
        assertThat(error.code()).hasToString(code);
        assertThat(error.errors()).extracting(FieldProblem::field).containsExactly(field);
    }
}
