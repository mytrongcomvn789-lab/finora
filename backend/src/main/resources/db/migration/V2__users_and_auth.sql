-- Người dùng, tuỳ chọn và token đặt lại mật khẩu (docs/DATABASE.md §4.1–4.3)

CREATE TABLE users (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email               VARCHAR(254) NOT NULL,
    password_hash       VARCHAR(100) NOT NULL,
    full_name           VARCHAR(100) NOT NULL,
    avatar_key          VARCHAR(255),
    password_changed_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    -- Email luôn là chữ thường nên unique trên chính cột này đã không phân biệt hoa thường
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_email_lowercase CHECK (email = lower(email))
);

-- FK của default_wallet_id thêm ở V3, sau khi có bảng wallets
CREATE TABLE user_preferences (
    user_id                   BIGINT        PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    theme                     VARCHAR(16)   NOT NULL DEFAULT 'SYSTEM',
    date_format               VARCHAR(16)   NOT NULL DEFAULT 'DD_MM_YYYY',
    number_format             VARCHAR(16)   NOT NULL DEFAULT 'DOT_GROUPING',
    budget_warning_threshold  NUMERIC(5, 2) NOT NULL DEFAULT 80,
    budget_exceeded_threshold NUMERIC(5, 2) NOT NULL DEFAULT 100,
    default_wallet_id         BIGINT,
    notification_settings     JSONB         NOT NULL DEFAULT '{"BUDGET":true,"GOAL":true,"RECURRING":true}',
    created_at                TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at                TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_user_preferences_theme CHECK (theme IN ('LIGHT', 'DARK', 'SYSTEM')),
    CONSTRAINT ck_user_preferences_date_format CHECK (date_format IN ('DD_MM_YYYY', 'YYYY_MM_DD')),
    CONSTRAINT ck_user_preferences_number_format CHECK (number_format IN ('DOT_GROUPING', 'COMMA_GROUPING')),
    CONSTRAINT ck_user_preferences_thresholds
        CHECK (budget_warning_threshold > 0 AND budget_warning_threshold < budget_exceeded_threshold)
);

CREATE TABLE password_reset_tokens (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id      BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash   CHAR(64)    NOT NULL,
    expires_at   TIMESTAMPTZ NOT NULL,
    used_at      TIMESTAMPTZ,
    requested_ip VARCHAR(45),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_password_reset_tokens_token_hash UNIQUE (token_hash)
);

CREATE INDEX ix_password_reset_tokens_user_id ON password_reset_tokens (user_id);
