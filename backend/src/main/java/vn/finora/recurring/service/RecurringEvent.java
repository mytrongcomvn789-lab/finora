package vn.finora.recurring.service;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Việc bộ lập lịch cần báo cho người dùng. */
public sealed interface RecurringEvent {

    Long userId();

    Long ruleId();

    /** @param date ngày mai, khi kỳ này đến hạn */
    record Upcoming(Long userId, Long ruleId, String name, BigDecimal amount, LocalDate date, boolean needsConfirmation)
            implements RecurringEvent {
    }

    /** @param expiresOn từ ngày này không xác nhận được nữa */
    record PendingConfirmation(Long userId, Long ruleId, Long executionId, String name, BigDecimal amount, LocalDate date,
            LocalDate expiresOn) implements RecurringEvent {
    }

    record Expired(Long userId, Long ruleId, Long executionId, String name, BigDecimal amount, LocalDate date) implements RecurringEvent {
    }

    record Failed(Long userId, Long ruleId, Long executionId, String name, BigDecimal amount, LocalDate date, String reason)
            implements RecurringEvent {
    }
}
