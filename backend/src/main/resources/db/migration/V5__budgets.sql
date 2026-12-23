-- Ngân sách (docs/DATABASE.md §4.8). Mức đã chi không lưu ở đây mà tính từ transactions.

CREATE TABLE budgets (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name        VARCHAR(100)   NOT NULL,
    category_id BIGINT,
    amount      NUMERIC(19, 2) NOT NULL,
    period      VARCHAR(16)    NOT NULL,
    start_date  DATE           NOT NULL,
    end_date    DATE,
    version     BIGINT         NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT fk_budgets_category FOREIGN KEY (user_id, category_id) REFERENCES categories (user_id, id),
    CONSTRAINT ck_budgets_amount CHECK (amount > 0 AND amount = TRUNC(amount)),
    CONSTRAINT ck_budgets_period CHECK (period IN ('WEEKLY', 'MONTHLY', 'YEARLY', 'CUSTOM')),
    CONSTRAINT ck_budgets_custom_end CHECK (period <> 'CUSTOM' OR end_date IS NOT NULL),
    CONSTRAINT ck_budgets_dates CHECK (end_date IS NULL OR end_date >= start_date)
);

-- category_id NULL là ngân sách tổng; unique thường không chặn được hai giá trị NULL nên cần hai index
CREATE UNIQUE INDEX uq_budgets_category_period ON budgets (user_id, category_id, period)
    WHERE category_id IS NOT NULL AND period <> 'CUSTOM';
CREATE UNIQUE INDEX uq_budgets_total_period ON budgets (user_id, period)
    WHERE category_id IS NULL AND period <> 'CUSTOM';
CREATE INDEX ix_budgets_user_id ON budgets (user_id);
