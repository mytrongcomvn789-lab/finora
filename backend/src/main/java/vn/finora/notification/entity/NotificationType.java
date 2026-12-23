package vn.finora.notification.entity;

public enum NotificationType {

    BUDGET_NEAR_LIMIT(NotificationGroup.BUDGET),
    BUDGET_EXCEEDED(NotificationGroup.BUDGET),
    GOAL_COMPLETED(NotificationGroup.GOAL),
    RECURRING_UPCOMING(NotificationGroup.RECURRING),
    RECURRING_PENDING_CONFIRMATION(NotificationGroup.RECURRING),
    RECURRING_EXPIRED(NotificationGroup.RECURRING),
    RECURRING_FAILED(NotificationGroup.RECURRING),
    ACCOUNT_PASSWORD_CHANGED(NotificationGroup.ACCOUNT),
    ACCOUNT_PASSWORD_RESET(NotificationGroup.ACCOUNT);

    private final NotificationGroup group;

    NotificationType(NotificationGroup group) {
        this.group = group;
    }

    public NotificationGroup group() {
        return group;
    }
}
