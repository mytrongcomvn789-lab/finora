package vn.finora.notification.service;

import org.springframework.stereotype.Component;
import vn.finora.notification.entity.NotificationType;
import vn.finora.notification.service.NotificationSender.Message;
import vn.finora.recurring.service.RecurringEvent;

@Component
class RecurringNotifications {

    private final NotificationSender sender;

    RecurringNotifications(NotificationSender sender) {
        this.sender = sender;
    }

    @AfterCommitListener
    public void on(RecurringEvent.Upcoming event) {
        sender.send(event.userId(), NotificationType.RECURRING_UPCOMING, "recurring-upcoming:%d:%s".formatted(event.ruleId(), event.date()),
                format -> new Message("Khoản định kỳ ngày mai", "\"%s\" (%s) %s ngày %s.".formatted(event.name(), format.money(event.amount()),
                        event.needsConfirmation() ? "sẽ chờ bạn xác nhận vào" : "sẽ được ghi vào", format.date(event.date())), link(event)));
    }

    @AfterCommitListener
    public void on(RecurringEvent.PendingConfirmation event) {
        sender.send(event.userId(), NotificationType.RECURRING_PENDING_CONFIRMATION, "recurring-pending:" + event.executionId(),
                format -> new Message("Khoản định kỳ chờ xác nhận", "Xác nhận \"%s\" (%s) của kỳ %s trước ngày %s."
                        .formatted(event.name(), format.money(event.amount()), format.date(event.date()), format.date(event.expiresOn())),
                        link(event)));
    }

    @AfterCommitListener
    public void on(RecurringEvent.Expired event) {
        sender.send(event.userId(), NotificationType.RECURRING_EXPIRED, "recurring-expired:" + event.executionId(),
                format -> new Message("Khoản định kỳ đã hết hạn xác nhận",
                        "Kỳ %s của \"%s\" (%s) không được ghi vì quá hạn xác nhận. Nếu vẫn có khoản này, hãy thêm giao dịch bằng tay."
                                .formatted(format.date(event.date()), event.name(), format.money(event.amount())), link(event)));
    }

    @AfterCommitListener
    public void on(RecurringEvent.Failed event) {
        sender.send(event.userId(), NotificationType.RECURRING_FAILED, "recurring-failed:" + event.executionId(),
                format -> new Message("Không ghi được khoản định kỳ", "Kỳ %s của \"%s\" (%s) không được ghi. Lý do: %s"
                        .formatted(format.date(event.date()), event.name(), format.money(event.amount()), event.reason()), link(event)));
    }

    private static String link(RecurringEvent event) {
        return "/recurring/" + event.ruleId();
    }
}
