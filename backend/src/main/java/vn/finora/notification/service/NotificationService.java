package vn.finora.notification.service;

import java.time.Clock;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.common.web.PageResponse;
import vn.finora.notification.dto.NotificationResponse;
import vn.finora.notification.entity.Notification;
import vn.finora.notification.repository.NotificationRepository;

@Service
public class NotificationService {

    private final NotificationRepository notifications;
    private final Clock clock;

    NotificationService(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    /** @param isRead null là lấy tất cả */
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(Long userId, Boolean isRead, int page, int size) {
        return PageResponse.from(notifications.findNewest(userId, isRead, PageRequest.of(page, size)).map(NotificationResponse::of));
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notifications.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationResponse markRead(Long userId, Long id) {
        Notification notification = notifications.findByIdAndUserId(id, userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        notification.markRead(clock.instant());
        return NotificationResponse.of(notification);
    }

    /** @return số thông báo vừa chuyển sang đã đọc */
    @Transactional
    public int markAllRead(Long userId) {
        return notifications.markAllRead(userId, clock.instant());
    }
}
