package vn.finora.notification.dto;

import java.time.OffsetDateTime;
import vn.finora.common.time.AppClock;
import vn.finora.notification.entity.Notification;
import vn.finora.notification.entity.NotificationType;

/** @param link đường dẫn trong ứng dụng, có thể null */
public record NotificationResponse(Long id, NotificationType type, String title, String body, String link, boolean isRead,
        OffsetDateTime createdAt) {

    public static NotificationResponse of(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getType(), notification.getTitle(), notification.getBody(),
                notification.getLink(), notification.isRead(), AppClock.toLocal(notification.getCreatedAt()));
    }
}
