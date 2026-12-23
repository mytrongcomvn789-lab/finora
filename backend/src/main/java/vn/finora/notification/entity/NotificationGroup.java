package vn.finora.notification.entity;

import vn.finora.settings.dto.SettingsResponse;

/** Nhóm thông báo người dùng bật, tắt trong Cài đặt. */
public enum NotificationGroup {

    BUDGET, GOAL, RECURRING, ACCOUNT;

    public boolean isEnabledIn(SettingsResponse.Notifications settings) {
        return switch (this) {
            case BUDGET -> settings.budget();
            case GOAL -> settings.goal();
            case RECURRING -> settings.recurring();
            case ACCOUNT -> settings.account();
        };
    }
}
