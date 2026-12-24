package vn.finora.notification.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.common.web.PageResponse;
import vn.finora.notification.dto.NotificationResponse;
import vn.finora.notification.dto.ReadAllResponse;
import vn.finora.notification.dto.UnreadCountResponse;
import vn.finora.notification.service.NotificationService;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notifications;

    NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    PageResponse<NotificationResponse> list(@AuthenticatedUserId Long userId,
            @RequestParam(required = false) Boolean isRead,
            @RequestParam(defaultValue = "0") @Min(0) @Max(PageResponse.MAX_PAGE) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return notifications.list(userId, isRead, page, size);
    }

    @GetMapping("/unread-count")
    UnreadCountResponse unreadCount(@AuthenticatedUserId Long userId) {
        return new UnreadCountResponse(notifications.unreadCount(userId));
    }

    @PatchMapping("/{id}/read")
    NotificationResponse markRead(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return notifications.markRead(userId, id);
    }

    @PatchMapping("/read-all")
    ReadAllResponse markAllRead(@AuthenticatedUserId Long userId) {
        return new ReadAllResponse(notifications.markAllRead(userId));
    }
}
