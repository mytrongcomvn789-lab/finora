-- Ví và danh mục (docs/DATABASE.md §4.4–4.5). Các UNIQUE bắt đầu bằng user_id là đích của khoá ngoại kép,
-- để bảng con không tham chiếu được dữ liệu của người khác (§1.1).

CREATE TABLE wallets (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id         BIGINT         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name            VARCHAR(100)   NOT NULL,
    type            VARCHAR(16)    NOT NULL,
    description     VARCHAR(500),
    currency        CHAR(3)        NOT NULL DEFAULT 'VND',
    current_balance NUMERIC(19, 2) NOT NULL DEFAULT 0,
    status          VARCHAR(16)    NOT NULL DEFAULT 'ACTIVE',
    archived_at     TIMESTAMPTZ,
    version         BIGINT         NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uq_wallets_user_id_id UNIQUE (user_id, id),
    CONSTRAINT ck_wallets_type CHECK (type IN ('CASH', 'BANK', 'E_WALLET', 'SAVINGS', 'OTHER')),
    CONSTRAINT ck_wallets_status CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    CONSTRAINT ck_wallets_currency CHECK (currency = 'VND'),
    CONSTRAINT ck_wallets_balance_whole CHECK (current_balance = TRUNC(current_balance)),
    CONSTRAINT ck_wallets_savings_non_negative CHECK (type <> 'SAVINGS' OR current_balance >= 0),
    CONSTRAINT ck_wallets_archived_at CHECK ((status = 'ARCHIVED') = (archived_at IS NOT NULL))
);

CREATE INDEX ix_wallets_user_id_status ON wallets (user_id, status);

CREATE TABLE categories (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name        VARCHAR(50) NOT NULL,
    type        VARCHAR(16) NOT NULL,
    icon        VARCHAR(50) NOT NULL,
    color       CHAR(7)     NOT NULL,
    description VARCHAR(255),
    is_default  BOOLEAN     NOT NULL DEFAULT false,
    system_key  VARCHAR(16),
    status      VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_categories_user_id_id UNIQUE (user_id, id),
    CONSTRAINT uq_categories_user_id_id_type UNIQUE (user_id, id, type),
    CONSTRAINT ck_categories_type CHECK (type IN ('INCOME', 'EXPENSE')),
    CONSTRAINT ck_categories_status CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    CONSTRAINT ck_categories_color CHECK (color ~ '^#[0-9A-Fa-f]{6}$'),
    CONSTRAINT ck_categories_system_key CHECK (system_key IS NULL
        OR (system_key = 'OTHER_INCOME' AND type = 'INCOME')
        OR (system_key = 'OTHER_EXPENSE' AND type = 'EXPENSE')),
    CONSTRAINT ck_categories_system_active CHECK (system_key IS NULL OR status = 'ACTIVE')
);

CREATE UNIQUE INDEX uq_categories_name ON categories (user_id, type, lower(name));
CREATE UNIQUE INDEX uq_categories_system_key ON categories (user_id, system_key) WHERE system_key IS NOT NULL;
CREATE INDEX ix_categories_user_id_type_status ON categories (user_id, type, status);

ALTER TABLE user_preferences
    ADD CONSTRAINT fk_user_preferences_default_wallet
        FOREIGN KEY (user_id, default_wallet_id) REFERENCES wallets (user_id, id);
