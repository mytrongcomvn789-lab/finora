package vn.finora.notification.service;

import java.time.Clock;
import java.util.function.Function;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.notification.entity.NotificationType;
import vn.finora.notification.repository.NotificationRepository;
import vn.finora.settings.dto.SettingsResponse;
import vn.finora.settings.service.SettingsService;
import vn.finora.settings.service.UserFormat;

/** Ghi thông báo nếu người dùng bật nhóm đó và việc này chưa được báo (docs/ARCHITECTURE.md §9.2). */
@Component
class NotificationSender {

    private final NotificationRepository notifications;
    private final SettingsService settings;
    private final Clock clock;

    NotificationSender(NotificationRepository notifications, SettingsService settings, Clock clock) {
        this.notifications = notifications;
        this.settings = settings;
        this.clock = clock;
    }

    /** @param link đường dẫn trong ứng dụng */
    record Message(String title, String body, String link) {
    }

    /** @param dedupKey xác định việc được báo; null là lần nào cũng báo */
    @Transactional(propagation = Propagation.MANDATORY)
    public void send(Long userId, NotificationType type, String dedupKey, Function<UserFormat, Message> content) {
        SettingsResponse preferences = settings.get(userId);
        if (!type.group().isEnabledIn(preferences.notifications())) {
            return;
        }
        Message message = content.apply(UserFormat.of(preferences));
        notifications.insertIfNew(userId, type.name(), message.title(), message.body(), message.link(), dedupKey, clock.instant());
    }
}
