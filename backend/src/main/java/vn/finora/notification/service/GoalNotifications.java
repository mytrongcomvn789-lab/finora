package vn.finora.notification.service;

import org.springframework.stereotype.Component;
import vn.finora.notification.entity.NotificationType;
import vn.finora.notification.service.NotificationSender.Message;
import vn.finora.savings.service.GoalCompletedEvent;

@Component
class GoalNotifications {

    private final NotificationSender sender;

    GoalNotifications(NotificationSender sender) {
        this.sender = sender;
    }

    @AfterCommitListener
    public void on(GoalCompletedEvent event) {
        sender.send(event.userId(), NotificationType.GOAL_COMPLETED, "goal-completed:" + event.goalId(),
                format -> new Message("Mục tiêu đã hoàn thành",
                        "Bạn đã tiết kiệm đủ %s cho mục tiêu \"%s\".".formatted(format.money(event.targetAmount()), event.name()),
                        "/goals/" + event.goalId()));
    }
}
