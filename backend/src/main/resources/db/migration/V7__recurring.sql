-- Giao dịch định kỳ (docs/DATABASE.md §4.11, §4.12).

CREATE TABLE recurring_transactions (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id       BIGINT         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name          VARCHAR(100)   NOT NULL,
    type          VARCHAR(16)    NOT NULL,
    amount        NUMERIC(19, 2) NOT NULL,
    wallet_id     BIGINT         NOT NULL,
    to_wallet_id  BIGINT,
    category_id   BIGINT,
    note          VARCHAR(1000),
    frequency     VARCHAR(16)    NOT NULL,
    mode          VARCHAR(16)    NOT NULL,
    start_date    DATE           NOT NULL,
    end_date      DATE,
    next_run_date DATE,
    status        VARCHAR(16)    NOT NULL DEFAULT 'ACTIVE',
    version       BIGINT         NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uq_recurring_user_id_id UNIQUE (user_id, id),
    CONSTRAINT fk_recurring_wallet FOREIGN KEY (user_id, wallet_id) REFERENCES wallets (user_id, id),
    CONSTRAINT fk_recurring_to_wallet FOREIGN KEY (user_id, to_wallet_id) REFERENCES wallets (user_id, id),
    CONSTRAINT fk_recurring_category FOREIGN KEY (user_id, category_id, type) REFERENCES categories (user_id, id, type),
    CONSTRAINT ck_recurring_amount CHECK (amount > 0 AND amount = TRUNC(amount)),
    CONSTRAINT ck_recurring_shape CHECK (
           (type IN ('INCOME', 'EXPENSE') AND category_id IS NOT NULL AND to_wallet_id IS NULL)
        OR (type = 'TRANSFER' AND category_id IS NULL AND to_wallet_id IS NOT NULL AND to_wallet_id <> wallet_id)),
    CONSTRAINT ck_recurring_frequency CHECK (frequency IN ('DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY')),
    CONSTRAINT ck_recurring_mode CHECK (mode IN ('AUTO', 'CONFIRM')),
    CONSTRAINT ck_recurring_dates CHECK (end_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_recurring_status CHECK (status IN ('ACTIVE', 'PAUSED', 'ENDED')),
    CONSTRAINT ck_recurring_next_run CHECK ((status = 'ENDED') = (next_run_date IS NULL))
);

CREATE INDEX ix_recurring_user ON recurring_transactions (user_id);
CREATE INDEX ix_recurring_due ON recurring_transactions (next_run_date) WHERE status = 'ACTIVE';
CREATE INDEX ix_recurring_wallet ON recurring_transactions (wallet_id);
CREATE INDEX ix_recurring_to_wallet ON recurring_transactions (to_wallet_id) WHERE to_wallet_id IS NOT NULL;
CREATE INDEX ix_recurring_category ON recurring_transactions (category_id) WHERE category_id IS NOT NULL;

-- Mỗi kỳ đúng một dòng: ràng buộc unique là chốt chặn cuối cùng để không tạo giao dịch trùng
CREATE TABLE recurring_execution_logs (
    id                       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id                  BIGINT         NOT NULL,
    recurring_transaction_id BIGINT         NOT NULL,
    scheduled_date           DATE           NOT NULL,
    status                   VARCHAR(24)    NOT NULL,
    transaction_id           BIGINT REFERENCES transactions (id) ON DELETE SET NULL,
    amount                   NUMERIC(19, 2) NOT NULL,
    expires_on               DATE,
    failure_reason           VARCHAR(500),
    processed_at             TIMESTAMPTZ,
    created_at               TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at               TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uq_execution_rule_date UNIQUE (recurring_transaction_id, scheduled_date),
    CONSTRAINT fk_execution_rule FOREIGN KEY (user_id, recurring_transaction_id)
        REFERENCES recurring_transactions (user_id, id) ON DELETE CASCADE,
    CONSTRAINT ck_execution_status CHECK (status IN ('PENDING_CONFIRMATION', 'COMPLETED', 'SKIPPED', 'EXPIRED', 'FAILED')),
    CONSTRAINT ck_execution_amount CHECK (amount > 0 AND amount = TRUNC(amount)),
    CONSTRAINT ck_execution_failure CHECK (status <> 'FAILED' OR failure_reason IS NOT NULL),
    CONSTRAINT ck_execution_expiry CHECK (status <> 'PENDING_CONFIRMATION' OR expires_on IS NOT NULL)
);

CREATE INDEX ix_execution_pending ON recurring_execution_logs (expires_on) WHERE status = 'PENDING_CONFIRMATION';
CREATE INDEX ix_execution_transaction ON recurring_execution_logs (transaction_id) WHERE transaction_id IS NOT NULL;

ALTER TABLE transactions ADD CONSTRAINT fk_transactions_recurring
    FOREIGN KEY (recurring_transaction_id) REFERENCES recurring_transactions (id) ON DELETE SET NULL;
