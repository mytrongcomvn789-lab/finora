package vn.finora.notification.service;

import org.springframework.stereotype.Component;
import vn.finora.auth.service.PasswordResetEvent;
import vn.finora.notification.entity.NotificationType;
import vn.finora.notification.service.NotificationSender.Message;
import vn.finora.user.service.PasswordChangedEvent;

/** Không có khoá chống trùng: mỗi lần mật khẩu thay đổi đều phải báo. */
@Component
class AccountNotifications {

    private static final String LINK = "/profile";
    private static final String NOT_YOU = " Nếu không phải bạn, hãy đổi mật khẩu ngay.";

    private final NotificationSender sender;

    AccountNotifications(NotificationSender sender) {
        this.sender = sender;
    }

    @AfterCommitListener
    public void on(PasswordChangedEvent event) {
        sender.send(event.userId(), NotificationType.ACCOUNT_PASSWORD_CHANGED, null, format -> new Message("Mật khẩu đã được đổi",
                "Mật khẩu vừa được đổi và các thiết bị khác đã bị đăng xuất." + NOT_YOU, LINK));
    }

    @AfterCommitListener
    public void on(PasswordResetEvent event) {
        sender.send(event.userId(), NotificationType.ACCOUNT_PASSWORD_RESET, null, format -> new Message("Mật khẩu đã được đặt lại",
                "Mật khẩu vừa được đặt lại qua email và mọi thiết bị đã bị đăng xuất." + NOT_YOU, LINK));
    }
}
