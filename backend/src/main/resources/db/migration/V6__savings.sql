-- Mục tiêu tiết kiệm (docs/DATABASE.md §4.9, §4.10). Số tiền hiện tại không lưu ở đây mà là số dư của ví tiết kiệm.

CREATE TABLE savings_goals (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id       BIGINT         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    wallet_id     BIGINT         NOT NULL,
    name          VARCHAR(100)   NOT NULL,
    description   VARCHAR(500),
    target_amount NUMERIC(19, 2) NOT NULL,
    start_date    DATE           NOT NULL,
    target_date   DATE,
    status        VARCHAR(16)    NOT NULL DEFAULT 'IN_PROGRESS',
    completed_at  TIMESTAMPTZ,
    version       BIGINT         NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uq_savings_goals_user_id_id UNIQUE (user_id, id),
    CONSTRAINT uq_savings_goals_wallet UNIQUE (wallet_id),
    CONSTRAINT fk_savings_goals_wallet FOREIGN KEY (user_id, wallet_id) REFERENCES wallets (user_id, id),
    CONSTRAINT ck_savings_goals_target_amount CHECK (target_amount > 0 AND target_amount = TRUNC(target_amount)),
    CONSTRAINT ck_savings_goals_dates CHECK (target_date IS NULL OR target_date >= start_date),
    CONSTRAINT ck_savings_goals_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT ck_savings_goals_completed_at CHECK ((status = 'COMPLETED') = (completed_at IS NOT NULL))
);

CREATE INDEX ix_savings_goals_user_status ON savings_goals (user_id, status);

-- Mỗi dòng đi theo một giao dịch TRANSFER; chống gửi lặp nằm ở transactions.client_request_id
CREATE TABLE goal_contributions (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id           BIGINT         NOT NULL,
    goal_id           BIGINT         NOT NULL,
    transaction_id    BIGINT         NOT NULL,
    direction         VARCHAR(16)    NOT NULL,
    amount            NUMERIC(19, 2) NOT NULL,
    contribution_date DATE           NOT NULL,
    deleted_at        TIMESTAMPTZ,
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uq_goal_contributions_transaction_goal UNIQUE (transaction_id, goal_id),
    CONSTRAINT fk_goal_contributions_goal FOREIGN KEY (user_id, goal_id)
        REFERENCES savings_goals (user_id, id) ON DELETE CASCADE,
    CONSTRAINT fk_goal_contributions_transaction FOREIGN KEY (user_id, transaction_id)
        REFERENCES transactions (user_id, id) ON DELETE CASCADE,
    CONSTRAINT ck_goal_contributions_direction CHECK (direction IN ('DEPOSIT', 'WITHDRAWAL')),
    CONSTRAINT ck_goal_contributions_amount CHECK (amount > 0 AND amount = TRUNC(amount))
);

CREATE INDEX ix_goal_contributions_goal_date ON goal_contributions (goal_id, contribution_date DESC) WHERE deleted_at IS NULL;
