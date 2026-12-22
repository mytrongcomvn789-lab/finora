-- Giao dịch và sổ cái (docs/DATABASE.md §4.6–4.7). Khoá ngoại để mặc định NO ACTION thay vì RESTRICT:
-- vẫn chặn xoá ví/danh mục đang dùng, nhưng cho phép CASCADE khi xoá cả người dùng. Vì vậy ledger_entries
-- cũng nối thẳng tới users: nếu chỉ xoá theo giao dịch thì bút toán bị xoá quá muộn và chặn việc xoá ví.

CREATE TABLE transactions (
    id                       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id                  BIGINT         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type                     VARCHAR(16)    NOT NULL,
    wallet_id                BIGINT         NOT NULL,
    to_wallet_id             BIGINT,
    category_id              BIGINT,
    amount                   NUMERIC(19, 2) NOT NULL,
    title                    VARCHAR(100),
    note                     VARCHAR(1000),
    transaction_date         DATE           NOT NULL,
    client_request_id        UUID,
    is_opening_balance       BOOLEAN        NOT NULL DEFAULT false,
    recurring_transaction_id BIGINT,
    deleted_at               TIMESTAMPTZ,
    version                  BIGINT         NOT NULL DEFAULT 0,
    created_at               TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at               TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uq_transactions_user_id_id UNIQUE (user_id, id),
    CONSTRAINT uq_transactions_client_request UNIQUE (user_id, client_request_id),
    CONSTRAINT fk_transactions_wallet FOREIGN KEY (user_id, wallet_id) REFERENCES wallets (user_id, id),
    CONSTRAINT fk_transactions_to_wallet FOREIGN KEY (user_id, to_wallet_id) REFERENCES wallets (user_id, id),
    CONSTRAINT fk_transactions_category FOREIGN KEY (user_id, category_id, type) REFERENCES categories (user_id, id, type),
    CONSTRAINT ck_transactions_type CHECK (type IN ('INCOME', 'EXPENSE', 'TRANSFER', 'ADJUSTMENT')),
    CONSTRAINT ck_transactions_amount_integer CHECK (amount = TRUNC(amount)),
    CONSTRAINT ck_transactions_shape CHECK (
           (type IN ('INCOME', 'EXPENSE') AND amount > 0 AND category_id IS NOT NULL AND to_wallet_id IS NULL)
        OR (type = 'TRANSFER' AND amount > 0 AND category_id IS NULL AND to_wallet_id IS NOT NULL AND to_wallet_id <> wallet_id)
        OR (type = 'ADJUSTMENT' AND amount <> 0 AND category_id IS NULL AND to_wallet_id IS NULL)),
    CONSTRAINT ck_transactions_opening CHECK (NOT is_opening_balance OR (type = 'ADJUSTMENT' AND client_request_id IS NULL))
);

CREATE UNIQUE INDEX uq_transactions_opening ON transactions (wallet_id) WHERE is_opening_balance AND deleted_at IS NULL;
CREATE INDEX ix_tx_user_date ON transactions (user_id, transaction_date DESC, id DESC) WHERE deleted_at IS NULL;
CREATE INDEX ix_tx_user_type_date ON transactions (user_id, type, transaction_date)
    INCLUDE (amount, category_id, wallet_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_tx_wallet_date ON transactions (wallet_id, transaction_date) WHERE deleted_at IS NULL;
CREATE INDEX ix_tx_to_wallet ON transactions (to_wallet_id) WHERE to_wallet_id IS NOT NULL AND deleted_at IS NULL;
CREATE INDEX ix_tx_category ON transactions (category_id) WHERE category_id IS NOT NULL;
CREATE INDEX ix_tx_deleted ON transactions (deleted_at) WHERE deleted_at IS NOT NULL;
CREATE INDEX ix_tx_recurring ON transactions (recurring_transaction_id) WHERE recurring_transaction_id IS NOT NULL;

CREATE TABLE ledger_entries (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id        BIGINT         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    transaction_id BIGINT         NOT NULL,
    wallet_id      BIGINT         NOT NULL,
    amount         NUMERIC(19, 2) NOT NULL,
    entry_date     DATE           NOT NULL,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uq_ledger_entries_transaction_wallet UNIQUE (transaction_id, wallet_id),
    CONSTRAINT fk_ledger_entries_transaction FOREIGN KEY (user_id, transaction_id)
        REFERENCES transactions (user_id, id) ON DELETE CASCADE,
    CONSTRAINT fk_ledger_entries_wallet FOREIGN KEY (user_id, wallet_id) REFERENCES wallets (user_id, id),
    CONSTRAINT ck_ledger_entries_amount CHECK (amount <> 0 AND amount = TRUNC(amount))
);

CREATE INDEX ix_ledger_entries_wallet_date ON ledger_entries (wallet_id, entry_date);
