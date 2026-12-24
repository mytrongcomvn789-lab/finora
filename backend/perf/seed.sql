-- Dữ liệu mẫu để đo hiệu năng (docs/ARCHITECTURE.md §14.4). Chỉ chạy trên database thử riêng, không chạy trên database đang dùng.
-- Cần một người dùng vừa đăng ký, chưa có ví. Tạo 50.000 giao dịch trong 5 năm cho người đó, và 20 người khác mỗi người 5.000.
\set ON_ERROR_STOP on
BEGIN;
SELECT setseed(0.42);

DO $$
BEGIN
    IF current_database() NOT LIKE '%perf%' THEN
        RAISE EXCEPTION 'Tên database phải có chữ "perf", đang là %', current_database();
    END IF;
    IF EXISTS (SELECT FROM wallets) OR (SELECT count(*) FROM users) <> 1 THEN
        RAISE EXCEPTION 'Database phải có đúng một người dùng và chưa có ví';
    END IF;
END $$;

INSERT INTO users (email, password_hash, full_name)
SELECT 'perf-' || n || '@example.com', (SELECT password_hash FROM users LIMIT 1), 'Người dùng ' || n FROM generate_series(1, 20) n;
INSERT INTO user_preferences (user_id) SELECT id FROM users WHERE id NOT IN (SELECT user_id FROM user_preferences);
INSERT INTO categories (user_id, name, type, icon, color, is_default, system_key)
SELECT u.id, c.name, c.type, c.icon, c.color, c.is_default, c.system_key
FROM users u CROSS JOIN categories c WHERE u.id <> c.user_id;

INSERT INTO wallets (user_id, name, type)
SELECT u.id, 'Ví ' || n, CASE WHEN n = 8 THEN 'SAVINGS' WHEN n = 1 THEN 'BANK' ELSE 'CASH' END
FROM users u CROSS JOIN generate_series(1, 8) n;

CREATE TEMP TABLE w ON COMMIT DROP AS SELECT user_id, id, row_number() OVER (PARTITION BY user_id ORDER BY id) AS n FROM wallets;
CREATE TEMP TABLE c ON COMMIT DROP AS
SELECT user_id, type, id, row_number() OVER (PARTITION BY user_id, type ORDER BY id) - 1 AS n, count(*) OVER (PARTITION BY user_id, type) AS total
FROM categories;
CREATE TEMP TABLE t ON COMMIT DROP AS
SELECT u.id AS user_id, CASE WHEN r < 0.82 THEN 'EXPENSE' WHEN r < 0.92 THEN 'INCOME' ELSE 'TRANSFER' END AS type,
       1 + floor(random() * random() * 7)::int AS wallet, floor(random() * random() * 1000)::int AS category,
       (1 + floor(random() * 500)) * 1000 AS amount, CURRENT_DATE - floor(random() * 1826)::int AS day, i
FROM (SELECT id, row_number() OVER (ORDER BY id) AS k FROM users) u
CROSS JOIN LATERAL (SELECT random() AS r, i FROM generate_series(1, CASE WHEN u.k = 1 THEN 50000 ELSE 5000 END) i) s;

INSERT INTO transactions (user_id, type, wallet_id, to_wallet_id, category_id, amount, title, note, transaction_date, client_request_id, deleted_at)
SELECT t.user_id, t.type, w.id, w2.id, c.id, CASE WHEN t.type = 'INCOME' THEN t.amount * 9 ELSE t.amount END,
       (ARRAY['Phở bò', 'Cà phê', 'Đi chợ', 'Xăng xe', 'Ăn trưa', 'Tiền điện', NULL])[1 + t.i % 7],
       CASE WHEN t.i % 5 = 0 THEN 'Ghi chú số ' || t.i END, t.day, gen_random_uuid(), CASE WHEN t.i % 100 = 0 THEN now() END
FROM t
JOIN w ON w.user_id = t.user_id AND w.n = t.wallet
LEFT JOIN w w2 ON w2.user_id = t.user_id AND t.type = 'TRANSFER' AND w2.n = t.wallet + 1
LEFT JOIN c ON c.user_id = t.user_id AND c.type = t.type AND c.n = t.category % c.total;

INSERT INTO ledger_entries (user_id, transaction_id, wallet_id, amount, entry_date)
SELECT user_id, id, wallet_id, CASE WHEN type = 'INCOME' THEN amount ELSE -amount END, transaction_date FROM transactions WHERE deleted_at IS NULL
UNION ALL
SELECT user_id, id, to_wallet_id, amount, transaction_date FROM transactions WHERE deleted_at IS NULL AND type = 'TRANSFER';
UPDATE wallets SET current_balance = COALESCE((SELECT sum(amount) FROM ledger_entries WHERE wallet_id = wallets.id), 0);

-- Mỗi danh mục chi một ngân sách tháng, thêm ngân sách tổng theo tuần, tháng, năm
INSERT INTO budgets (user_id, name, category_id, amount, period, start_date)
SELECT user_id, 'Ngân sách ' || id, id, 5000000, 'MONTHLY', date_trunc('month', CURRENT_DATE - interval '4 years') FROM categories WHERE type = 'EXPENSE';
INSERT INTO budgets (user_id, name, amount, period, start_date)
SELECT u.id, 'Tổng chi ' || p, 20000000, p, date_trunc('year', CURRENT_DATE - interval '4 years')
FROM users u CROSS JOIN unnest(ARRAY['WEEKLY', 'MONTHLY', 'YEARLY']) p;
INSERT INTO savings_goals (user_id, wallet_id, name, target_amount, start_date)
SELECT user_id, id, 'Quỹ dự phòng', 90000000000, CURRENT_DATE - 1000 FROM w WHERE n = 8;
INSERT INTO goal_contributions (user_id, goal_id, transaction_id, direction, amount, contribution_date)
SELECT t.user_id, g.id, t.id, 'DEPOSIT', t.amount, t.transaction_date
FROM transactions t JOIN savings_goals g ON g.wallet_id = t.to_wallet_id WHERE t.deleted_at IS NULL;
INSERT INTO recurring_transactions (user_id, name, type, amount, wallet_id, category_id, frequency, mode, start_date, next_run_date)
SELECT w.user_id, 'Định kỳ ' || i, 'EXPENSE', 100000, w.id, c.id, 'MONTHLY', 'AUTO', CURRENT_DATE - 1800, CURRENT_DATE + 1 + i
FROM w JOIN c ON c.user_id = w.user_id AND c.type = 'EXPENSE' AND c.n = 0 CROSS JOIN generate_series(1, 20) i WHERE w.n = 1;
INSERT INTO recurring_execution_logs (user_id, recurring_transaction_id, scheduled_date, status, amount, processed_at)
SELECT user_id, id, start_date + 30 * k, 'COMPLETED', amount, now() FROM recurring_transactions CROSS JOIN generate_series(0, 59) k;
INSERT INTO notifications (user_id, type, title, body)
SELECT id, 'BUDGET_EXCEEDED', 'Thông báo ' || k, 'Nội dung ' || k FROM users CROSS JOIN generate_series(1, 1000) k;
COMMIT;
-- Như autovacuum làm trên database thật; thiếu bước này thì index-only scan vẫn phải đọc bảng
VACUUM ANALYZE;
SELECT (SELECT count(*) FROM transactions) AS transactions, (SELECT count(*) FROM ledger_entries) AS ledger_entries,
       (SELECT count(*) FROM (SELECT w.id FROM wallets w LEFT JOIN ledger_entries l ON l.wallet_id = w.id
                              GROUP BY w.id HAVING w.current_balance <> COALESCE(sum(l.amount), 0)) x) AS mismatched_wallets;
