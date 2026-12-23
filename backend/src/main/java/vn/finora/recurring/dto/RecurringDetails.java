package vn.finora.recurring.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import vn.finora.recurring.entity.RecurringFrequency;
import vn.finora.recurring.entity.RecurringMode;
import vn.finora.recurring.entity.RecurringTransactionType;

/** Phần nội dung chung của request tạo và sửa quy tắc định kỳ. */
public interface RecurringDetails {

    String name();

    RecurringTransactionType type();

    BigDecimal amount();

    Long walletId();

    Long toWalletId();

    Long categoryId();

    String note();

    RecurringFrequency frequency();

    RecurringMode mode();

    LocalDate startDate();

    LocalDate endDate();
}
