-- Thông báo trong ứng dụng (docs/DATABASE.md §4.13).

CREATE TABLE notifications (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type       VARCHAR(40)   NOT NULL,
    title      VARCHAR(150)  NOT NULL,
    body       VARCHAR(1000) NOT NULL,
    link       VARCHAR(255),
    is_read    BOOLEAN       NOT NULL DEFAULT FALSE,
    read_at    TIMESTAMPTZ,
    dedup_key  VARCHAR(150),
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_notifications_type CHECK (type IN (
        'BUDGET_NEAR_LIMIT', 'BUDGET_EXCEEDED', 'GOAL_COMPLETED', 'RECURRING_UPCOMING', 'RECURRING_PENDING_CONFIRMATION',
        'RECURRING_EXPIRED', 'RECURRING_FAILED', 'ACCOUNT_PASSWORD_CHANGED', 'ACCOUNT_PASSWORD_RESET')),
    CONSTRAINT ck_notifications_read CHECK (is_read = (read_at IS NOT NULL))
);

-- Cùng một việc chỉ báo một lần; thông báo tài khoản không có khoá nên lần nào cũng báo
CREATE UNIQUE INDEX uq_notifications_dedup ON notifications (user_id, dedup_key) WHERE dedup_key IS NOT NULL;
CREATE INDEX ix_notifications_user_created ON notifications (user_id, created_at DESC, id DESC);
CREATE INDEX ix_notifications_unread ON notifications (user_id) WHERE is_read = FALSE;
