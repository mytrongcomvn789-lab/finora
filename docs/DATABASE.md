# Finora: Thiết kế cơ sở dữ liệu

> Nguồn: `docs/PRD.md` (§21 và Phụ lục A), `.claude/rules/business-rules.md`, `.claude/rules/database-migrations.md`.
> Các giả định trong tài liệu này đã được product owner duyệt ngày 22/12/2026 (PRD Phụ lục A, A30–A39).
> Tài liệu này là nguồn chuẩn cho tên bảng, tên cột và enum. `ARCHITECTURE.md` và `API_SPECIFICATION.md` phải dùng đúng các tên ở đây.

---

## 1. Quy ước chung

| Chủ đề | Quy ước |
|---|---|
| Hệ quản trị | PostgreSQL 17 (cố định phiên bản trong `docker-compose.yml` và Testcontainers) |
| Khoá chính | `id BIGINT GENERATED ALWAYS AS IDENTITY`. Riêng `user_preferences` dùng `user_id` làm khoá chính |
| Tên | `snake_case`, tên bảng số nhiều, cột khoá ngoại dạng `<bảng số ít>_id` |
| Tiền | `NUMERIC(19,2)`. VND nhập số nguyên nên mọi cột tiền có `CHECK (x = TRUNC(x))` |
| Thời điểm | `TIMESTAMPTZ`, lưu UTC, mặc định `now()` |
| Ngày nghiệp vụ | `DATE` (ngày giao dịch, ngày bắt đầu/kết thúc, ngày dự kiến), hiểu theo giờ `Asia/Ho_Chi_Minh` |
| Enum | `VARCHAR(32)` kèm `CHECK (col IN (...))`, không dùng kiểu `ENUM` của PostgreSQL vì khó thêm giá trị qua migration. Entity map bằng `@Enumerated(EnumType.STRING)` |
| Thời gian ghi | Mọi bảng nghiệp vụ có `created_at` và `updated_at` (`TIMESTAMPTZ NOT NULL DEFAULT now()`); `updated_at` do JPA (`@UpdateTimestamp`) cập nhật |
| Khoá lạc quan | Cột `version BIGINT NOT NULL DEFAULT 0` (`@Version`) trên `wallets`, `transactions`, `budgets`, `savings_goals`, `recurring_transactions` |
| Xoá mềm | Chỉ `transactions` và `goal_contributions` có `deleted_at`. Các bảng khác xoá cứng |
| Tiền tệ | `wallets.currency CHAR(3) NOT NULL DEFAULT 'VND' CHECK (currency = 'VND')` |

### 1.1. Cô lập dữ liệu ở tầng database

Ngoài việc service luôn lọc theo `user_id` (xem `security.md`), database tự chặn tham chiếu chéo người dùng bằng **khoá ngoại kép**:

- Bảng cha có `UNIQUE (user_id, id)`: `wallets`, `categories`, `transactions`, `savings_goals`, `recurring_transactions`.
- Bảng con tham chiếu bằng `(user_id, <x>_id)`. Ví dụ `transactions (user_id, wallet_id) REFERENCES wallets (user_id, id)`.
- Với cột cho phép `NULL`, khoá ngoại kép dùng `MATCH SIMPLE` (mặc định): khi `<x>_id` là `NULL` thì không kiểm tra.

Như vậy một giao dịch của người A không thể trỏ tới ví hay danh mục của người B, kể cả khi code có lỗi.

Khoá ngoại tới `wallets`, `categories` để mặc định `NO ACTION`, không dùng `RESTRICT`: vẫn chặn xoá bản ghi đang được dùng, nhưng cho phép xoá cả người dùng bằng `CASCADE`. Để việc đó chạy được, mọi bảng con (kể cả `ledger_entries`) nối thẳng `user_id → users.id ON DELETE CASCADE`.

### 1.2. Khớp loại danh mục với loại giao dịch

`categories` có thêm `UNIQUE (user_id, id, type)`. `transactions` và `recurring_transactions` tham chiếu `(user_id, category_id, type) REFERENCES categories (user_id, id, type)`. Vì `CHECK` bắt buộc chỉ `INCOME`/`EXPENSE` mới có danh mục, khoá ngoại này đảm bảo giao dịch `EXPENSE` chỉ dùng danh mục `EXPENSE` và ngược lại (PRD §8.5 quy tắc 5–6).

---

## 2. ERD

```mermaid
erDiagram
    users ||--|| user_preferences : "có"
    users ||--o{ password_reset_tokens : "yêu cầu"
    users ||--o{ wallets : "sở hữu"
    users ||--o{ categories : "sở hữu"
    users ||--o{ transactions : "sở hữu"
    users ||--o{ budgets : "sở hữu"
    users ||--o{ savings_goals : "sở hữu"
    users ||--o{ recurring_transactions : "sở hữu"
    users ||--o{ notifications : "nhận"

    wallets ||--o{ transactions : "ví nguồn"
    wallets ||--o{ transactions : "ví đích (TRANSFER)"
    categories |o--o{ transactions : "phân loại"
    transactions ||--|{ ledger_entries : "sinh bút toán"
    wallets ||--o{ ledger_entries : "ghi vào"

    categories |o--o{ budgets : "giới hạn (null = tổng)"

    wallets ||--o| savings_goals : "ví SAVINGS"
    savings_goals ||--o{ goal_contributions : "góp/rút"
    transactions ||--o{ goal_contributions : "TRANSFER tương ứng"

    wallets ||--o{ recurring_transactions : "ví nguồn/đích"
    categories |o--o{ recurring_transactions : "phân loại"
    recurring_transactions ||--o{ recurring_execution_logs : "các kỳ"
    transactions |o--o| recurring_execution_logs : "kết quả"
    recurring_transactions |o--o{ transactions : "tạo ra"

    users {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar full_name
        varchar avatar_key
        timestamptz password_changed_at
    }
    user_preferences {
        bigint user_id PK,FK
        varchar theme
        varchar date_format
        varchar number_format
        numeric budget_warning_threshold
        numeric budget_exceeded_threshold
        bigint default_wallet_id FK
        jsonb notification_settings
    }
    password_reset_tokens {
        bigint id PK
        bigint user_id FK
        char token_hash UK
        timestamptz expires_at
        timestamptz used_at
    }
    wallets {
        bigint id PK
        bigint user_id FK
        varchar name
        varchar type
        char currency
        numeric current_balance
        varchar status
        bigint version
    }
    categories {
        bigint id PK
        bigint user_id FK
        varchar name
        varchar type
        varchar icon
        char color
        boolean is_default
        varchar system_key
        varchar status
    }
    transactions {
        bigint id PK
        bigint user_id FK
        varchar type
        bigint wallet_id FK
        bigint to_wallet_id FK
        bigint category_id FK
        numeric amount
        varchar title
        text note
        date transaction_date
        uuid client_request_id
        boolean is_opening_balance
        bigint recurring_transaction_id FK
        timestamptz deleted_at
        bigint version
    }
    ledger_entries {
        bigint id PK
        bigint user_id FK
        bigint transaction_id FK
        bigint wallet_id FK
        numeric amount
        date entry_date
    }
    budgets {
        bigint id PK
        bigint user_id FK
        varchar name
        bigint category_id FK
        numeric amount
        varchar period
        date start_date
        date end_date
    }
    savings_goals {
        bigint id PK
        bigint user_id FK
        bigint wallet_id FK,UK
        varchar name
        numeric target_amount
        date start_date
        date target_date
        varchar status
    }
    goal_contributions {
        bigint id PK
        bigint user_id FK
        bigint goal_id FK
        bigint transaction_id FK
        varchar direction
        numeric amount
        date contribution_date
        timestamptz deleted_at
    }
    recurring_transactions {
        bigint id PK
        bigint user_id FK
        varchar name
        varchar type
        numeric amount
        bigint wallet_id FK
        bigint to_wallet_id FK
        bigint category_id FK
        varchar frequency
        varchar mode
        date start_date
        date end_date
        date next_run_date
        varchar status
    }
    recurring_execution_logs {
        bigint id PK
        bigint user_id FK
        bigint recurring_transaction_id FK
        date scheduled_date
        varchar status
        bigint transaction_id FK
        numeric amount
        date expires_on
        text failure_reason
    }
    notifications {
        bigint id PK
        bigint user_id FK
        varchar type
        varchar title
        text body
        varchar link
        boolean is_read
        varchar dedup_key
    }
```

Hai bảng `spring_session` và `spring_session_attributes` do Spring Session quản lý, không có quan hệ khoá ngoại với bảng nghiệp vụ nên không vẽ trong ERD.

---

## 3. Enum

| Enum | Giá trị | Dùng ở |
|---|---|---|
| `WalletType` | `CASH`, `BANK`, `E_WALLET`, `SAVINGS`, `OTHER` | `wallets.type` |
| `WalletStatus` | `ACTIVE`, `ARCHIVED` | `wallets.status` |
| `CategoryType` | `INCOME`, `EXPENSE` | `categories.type` |
| `CategoryStatus` | `ACTIVE`, `ARCHIVED` | `categories.status` |
| `CategorySystemKey` | `OTHER_INCOME`, `OTHER_EXPENSE` | `categories.system_key` (danh mục "Khác") |
| `TransactionType` | `INCOME`, `EXPENSE`, `TRANSFER`, `ADJUSTMENT` | `transactions.type` |
| `RecurringTransactionType` | `INCOME`, `EXPENSE`, `TRANSFER` | `recurring_transactions.type` |
| `BudgetPeriod` | `WEEKLY`, `MONTHLY`, `YEARLY`, `CUSTOM` | `budgets.period` |
| `GoalStatus` | `IN_PROGRESS`, `COMPLETED`, `CANCELLED` | `savings_goals.status` |
| `ContributionDirection` | `DEPOSIT`, `WITHDRAWAL` | `goal_contributions.direction` |
| `RecurringFrequency` | `DAILY`, `WEEKLY`, `MONTHLY`, `YEARLY` | `recurring_transactions.frequency` |
| `RecurringMode` | `AUTO`, `CONFIRM` | `recurring_transactions.mode` |
| `RecurringStatus` | `ACTIVE`, `PAUSED`, `ENDED` | `recurring_transactions.status` |
| `ExecutionStatus` | `PENDING_CONFIRMATION`, `COMPLETED`, `SKIPPED`, `EXPIRED`, `FAILED` | `recurring_execution_logs.status` |
| `NotificationType` | `BUDGET_NEAR_LIMIT`, `BUDGET_EXCEEDED`, `GOAL_COMPLETED`, `RECURRING_UPCOMING`, `RECURRING_PENDING_CONFIRMATION`, `RECURRING_EXPIRED`, `RECURRING_FAILED`, `ACCOUNT_PASSWORD_CHANGED`, `ACCOUNT_PASSWORD_RESET` | `notifications.type` |
| `NotificationGroup` | `BUDGET`, `GOAL`, `RECURRING`, `ACCOUNT` | khoá trong `user_preferences.notification_settings`; `ACCOUNT` không tắt được |
| `ThemePreference` | `LIGHT`, `DARK`, `SYSTEM` | `user_preferences.theme` |
| `DateFormat` | `DD_MM_YYYY` (`21/12/2026`), `YYYY_MM_DD` (`2026-12-21`) | `user_preferences.date_format` |
| `NumberFormat` | `DOT_GROUPING` (`1.250.000`), `COMMA_GROUPING` (`1,250,000`) | `user_preferences.number_format` |

Nhóm thông báo của từng `NotificationType`: `BUDGET_*` → `BUDGET`; `GOAL_COMPLETED` → `GOAL`; `RECURRING_*` → `RECURRING`; `ACCOUNT_*` → `ACCOUNT`.

---

## 4. Mô tả từng bảng

Ký hiệu cột "Null": `N` = `NOT NULL`, `Y` = cho phép `NULL`.

### 4.1. `users`

| Cột | Kiểu | Null | Mặc định | Ghi chú |
|---|---|---|---|---|
| `id` | `BIGINT` identity | N | | PK |
| `email` | `VARCHAR(254)` | N | | Lưu dạng chữ thường (service chuẩn hoá trước khi lưu) |
| `password_hash` | `VARCHAR(100)` | N | | BCrypt (cost 12) |
| `full_name` | `VARCHAR(100)` | N | | |
| `avatar_key` | `VARCHAR(255)` | Y | | Khoá object trên R2; `NULL` thì hiển thị chữ cái đầu |
| `password_changed_at` | `TIMESTAMPTZ` | N | `now()` | |
| `created_at`, `updated_at` | `TIMESTAMPTZ` | N | `now()` | |

- Unique: `uq_users_email` trên `email` (luôn là chữ thường nhờ ràng buộc bên dưới).
- Ràng buộc: `CHECK (email = lower(email))`.

### 4.2. `user_preferences`

| Cột | Kiểu | Null | Mặc định | Ghi chú |
|---|---|---|---|---|
| `user_id` | `BIGINT` | N | | PK, FK → `users.id` `ON DELETE CASCADE` |
| `theme` | `VARCHAR(16)` | N | `'SYSTEM'` | `ThemePreference` |
| `date_format` | `VARCHAR(16)` | N | `'DD_MM_YYYY'` | `DateFormat` |
| `number_format` | `VARCHAR(16)` | N | `'DOT_GROUPING'` | `NumberFormat` |
| `budget_warning_threshold` | `NUMERIC(5,2)` | N | `80` | PRD §9.5; MVP chỉ hiển thị, chưa cho sửa |
| `budget_exceeded_threshold` | `NUMERIC(5,2)` | N | `100` | như trên |
| `default_wallet_id` | `BIGINT` | Y | | Ví chọn sẵn trên form giao dịch |
| `notification_settings` | `JSONB` | N | `'{"BUDGET":true,"GOAL":true,"RECURRING":true}'` | |
| `created_at`, `updated_at` | `TIMESTAMPTZ` | N | `now()` | |

- `CHECK (budget_warning_threshold > 0 AND budget_warning_threshold < budget_exceeded_threshold)`.
- FK kép `(user_id, default_wallet_id) → wallets (user_id, id)`. Khi ví bị lưu trữ hoặc xoá, service đặt `default_wallet_id = NULL` (không dùng `ON DELETE SET NULL` vì khoá ngoại kép sẽ đặt cả `user_id` về `NULL`).
- "Tuỳ chọn tài chính" ở PRD §4.3 = ngưỡng ngân sách (chỉ hiển thị) + ví mặc định.

### 4.3. `password_reset_tokens`

| Cột | Kiểu | Null | Mặc định | Ghi chú |
|---|---|---|---|---|
| `id` | `BIGINT` identity | N | | PK |
| `user_id` | `BIGINT` | N | | FK → `users.id` `ON DELETE CASCADE` |
| `token_hash` | `CHAR(64)` | N | | SHA-256 hex của token gốc; token gốc chỉ có trong email |
| `expires_at` | `TIMESTAMPTZ` | N | | `created_at + 30 phút` |
| `used_at` | `TIMESTAMPTZ` | Y | | Khác `NULL` nghĩa là đã dùng |
| `requested_ip` | `VARCHAR(45)` | Y | | Phục vụ điều tra |
| `created_at` | `TIMESTAMPTZ` | N | `now()` | |

- Unique: `token_hash`.
- Index: `(user_id)`.
- Khi tạo token mới, service đánh dấu mọi token chưa dùng của người dùng là đã dùng, nên mỗi lúc chỉ có một liên kết còn hiệu lực.
- Job dọn dẹp xoá token hết hạn quá 7 ngày.

### 4.4. `wallets`

| Cột | Kiểu | Null | Mặc định | Ghi chú |
|---|---|---|---|---|
| `id` | `BIGINT` identity | N | | PK |
| `user_id` | `BIGINT` | N | | FK → `users.id` `ON DELETE CASCADE` |
| `name` | `VARCHAR(100)` | N | | Không bắt buộc unique |
| `type` | `VARCHAR(16)` | N | | `WalletType` |
| `description` | `VARCHAR(500)` | Y | | |
| `currency` | `CHAR(3)` | N | `'VND'` | `CHECK (currency = 'VND')` |
| `current_balance` | `NUMERIC(19,2)` | N | `0` | Cache của `SUM(ledger_entries.amount)`; chỉ `LedgerService` được ghi. Entity map `updatable = false` để lưu các trường khác không ghi đè số dư (`ARCHITECTURE.md` §6.2) |
| `status` | `VARCHAR(16)` | N | `'ACTIVE'` | `WalletStatus` |
| `archived_at` | `TIMESTAMPTZ` | Y | | |
| `version` | `BIGINT` | N | `0` | |
| `created_at`, `updated_at` | `TIMESTAMPTZ` | N | `now()` | |

- Unique: `uq_wallets_user_id_id (user_id, id)` (đích của khoá ngoại kép).
- Ràng buộc:
  - `ck_wallets_savings_non_negative`: `CHECK (type <> 'SAVINGS' OR current_balance >= 0)`. Đây là lớp chặn cuối cùng cho quy tắc ví tiết kiệm không âm (A23); service vẫn kiểm tra trước để trả lỗi nghiệp vụ rõ ràng.
  - `CHECK (current_balance = TRUNC(current_balance))`.
  - `CHECK ((status = 'ARCHIVED') = (archived_at IS NOT NULL))`.
- Index: `(user_id, status)`.
- Không có cột `initial_balance`. Số dư ban đầu đọc từ giao dịch `is_opening_balance = true` của ví (bằng `0` nếu không có).

### 4.5. `categories`

| Cột | Kiểu | Null | Mặc định | Ghi chú |
|---|---|---|---|---|
| `id` | `BIGINT` identity | N | | PK |
| `user_id` | `BIGINT` | N | | FK → `users.id` `ON DELETE CASCADE` |
| `name` | `VARCHAR(50)` | N | | |
| `type` | `VARCHAR(16)` | N | | `CategoryType` |
| `icon` | `VARCHAR(50)` | N | | Tên icon lucide trong danh sách cho phép (xem `UI_GUIDELINES.md`) |
| `color` | `CHAR(7)` | N | | `#RRGGBB` |
| `description` | `VARCHAR(255)` | Y | | |
| `is_default` | `BOOLEAN` | N | `false` | Được sao chép từ bộ mặc định khi đăng ký |
| `system_key` | `VARCHAR(16)` | Y | | `CategorySystemKey`; chỉ hai danh mục "Khác" có giá trị |
| `status` | `VARCHAR(16)` | N | `'ACTIVE'` | `CategoryStatus` |
| `created_at`, `updated_at` | `TIMESTAMPTZ` | N | `now()` | |

- Unique:
  - `(user_id, id)` và `(user_id, id, type)`: đích của khoá ngoại kép.
  - `uq_categories_name`: `(user_id, type, lower(name))`.
  - `uq_categories_system_key`: `(user_id, system_key) WHERE system_key IS NOT NULL`.
- Ràng buộc:
  - `CHECK (color ~ '^#[0-9A-Fa-f]{6}$')`.
  - `CHECK (system_key IS NULL OR (system_key = 'OTHER_INCOME' AND type = 'INCOME') OR (system_key = 'OTHER_EXPENSE' AND type = 'EXPENSE'))`.
  - `CHECK (system_key IS NULL OR status = 'ACTIVE')`: danh mục "Khác" không lưu trữ được.
- Index: `(user_id, type, status)`.

### 4.6. `transactions`

| Cột | Kiểu | Null | Mặc định | Ghi chú |
|---|---|---|---|---|
| `id` | `BIGINT` identity | N | | PK |
| `user_id` | `BIGINT` | N | | FK → `users.id` `ON DELETE CASCADE` |
| `type` | `VARCHAR(16)` | N | | `TransactionType` |
| `wallet_id` | `BIGINT` | N | | Ví (với `TRANSFER` là ví nguồn) |
| `to_wallet_id` | `BIGINT` | Y | | Chỉ với `TRANSFER` |
| `category_id` | `BIGINT` | Y | | Chỉ với `INCOME`/`EXPENSE` |
| `amount` | `NUMERIC(19,2)` | N | | Dương; riêng `ADJUSTMENT` có dấu |
| `title` | `VARCHAR(100)` | Y | | Bỏ trống thì hiển thị tên danh mục (A9) |
| `note` | `VARCHAR(1000)` | Y | | |
| `transaction_date` | `DATE` | N | | |
| `client_request_id` | `UUID` | Y | | Chống gửi lặp (A15); `NULL` với giao dịch do hệ thống tạo |
| `is_opening_balance` | `BOOLEAN` | N | `false` | Giao dịch "Số dư đầu kỳ" của ví |
| `recurring_transaction_id` | `BIGINT` | Y | | FK → `recurring_transactions.id` `ON DELETE SET NULL` |
| `deleted_at` | `TIMESTAMPTZ` | Y | | Xoá mềm |
| `version` | `BIGINT` | N | `0` | |
| `created_at`, `updated_at` | `TIMESTAMPTZ` | N | `now()` | |

Khoá ngoại:

- `(user_id, wallet_id) → wallets (user_id, id)` `ON DELETE NO ACTION`.
- `(user_id, to_wallet_id) → wallets (user_id, id)` `ON DELETE NO ACTION`.
- `(user_id, category_id, type) → categories (user_id, id, type)` `ON DELETE NO ACTION`.

Ràng buộc `CHECK`:

```sql
CONSTRAINT ck_transactions_type CHECK (type IN ('INCOME','EXPENSE','TRANSFER','ADJUSTMENT')),
CONSTRAINT ck_transactions_amount_integer CHECK (amount = TRUNC(amount)),
CONSTRAINT ck_transactions_shape CHECK (
     (type IN ('INCOME','EXPENSE') AND amount > 0 AND category_id IS NOT NULL AND to_wallet_id IS NULL)
  OR (type = 'TRANSFER'   AND amount > 0 AND category_id IS NULL AND to_wallet_id IS NOT NULL AND to_wallet_id <> wallet_id)
  OR (type = 'ADJUSTMENT' AND amount <> 0 AND category_id IS NULL AND to_wallet_id IS NULL)
),
CONSTRAINT ck_transactions_opening CHECK (NOT is_opening_balance OR (type = 'ADJUSTMENT' AND client_request_id IS NULL))
```

Unique:

- `(user_id, id)`: đích khoá ngoại kép.
- `uq_transactions_client_request`: `(user_id, client_request_id)`. Áp dụng cả bản ghi đã xoá mềm (gửi lặp vẫn trả về bản ghi cũ).
- `uq_transactions_opening`: `(wallet_id) WHERE is_opening_balance AND deleted_at IS NULL`.

Index (phần lớn là index một phần `WHERE deleted_at IS NULL`):

| Index | Cột | Phục vụ |
|---|---|---|
| `ix_tx_user_date` | `(user_id, transaction_date DESC, id DESC) WHERE deleted_at IS NULL` | danh sách, lọc theo thời gian, dashboard |
| `ix_tx_user_type_date` | `(user_id, type, transaction_date) INCLUDE (amount, category_id, wallet_id) WHERE deleted_at IS NULL` | tổng thu/chi, ngân sách, báo cáo (index-only scan) |
| `ix_tx_wallet_date` | `(wallet_id, transaction_date) WHERE deleted_at IS NULL` | lịch sử ví |
| `ix_tx_to_wallet` | `(to_wallet_id) WHERE to_wallet_id IS NOT NULL AND deleted_at IS NULL` | lịch sử ví đích |
| `ix_tx_category` | `(category_id) WHERE category_id IS NOT NULL` | kiểm tra "danh mục đã có giao dịch" |
| `ix_tx_deleted` | `(deleted_at) WHERE deleted_at IS NOT NULL` | job xoá vĩnh viễn sau 30 ngày |
| `ix_tx_recurring` | `(recurring_transaction_id) WHERE recurring_transaction_id IS NOT NULL` | |

Tìm từ khoá (`title`, `note`) dùng `ILIKE` trên tập đã lọc theo `user_id`; với lượng dữ liệu cá nhân là đủ. Nếu sau này chậm, thêm `pg_trgm` (hỏi trước khi thêm).

Quy tắc không thể hiện được bằng ràng buộc DB (service đảm bảo):

- Ví/danh mục phải `ACTIVE` khi **tạo mới** hoặc khi **đổi sang** ví/danh mục khác lúc sửa (PRD §8.5.13; giao dịch cũ trên ví/danh mục đã lưu trữ vẫn sửa được các trường khác).
- `ADJUSTMENT` chỉ được tạo qua API ví; không đổi loại từ/sang `ADJUSTMENT`.
- Giao dịch số dư đầu kỳ chỉ sửa/xoá qua API ví.
- `transaction_date` không được lớn hơn hôm nay theo giờ Việt Nam.

### 4.7. `ledger_entries`

| Cột | Kiểu | Null | Mặc định | Ghi chú |
|---|---|---|---|---|
| `id` | `BIGINT` identity | N | | PK |
| `user_id` | `BIGINT` | N | | FK → `users.id` `ON DELETE CASCADE` |
| `transaction_id` | `BIGINT` | N | | |
| `wallet_id` | `BIGINT` | N | | |
| `amount` | `NUMERIC(19,2)` | N | | Có dấu, khác 0 |
| `entry_date` | `DATE` | N | | Bản sao `transactions.transaction_date`, phục vụ báo cáo biến động số dư |
| `created_at` | `TIMESTAMPTZ` | N | `now()` | Bút toán không bao giờ được sửa, chỉ xoá rồi tạo lại, nên không có `updated_at` |

- FK kép `(user_id, transaction_id) → transactions (user_id, id)` `ON DELETE CASCADE`.
- FK kép `(user_id, wallet_id) → wallets (user_id, id)` `ON DELETE NO ACTION`.
- `CHECK (amount <> 0 AND amount = TRUNC(amount))`.
- Unique `(transaction_id, wallet_id)`: một giao dịch có tối đa một bút toán cho mỗi ví.
- Index `(wallet_id, entry_date)`.
- Bất biến: tổng `amount` theo `wallet_id` = `wallets.current_balance`; giao dịch đã xoá mềm không có bút toán.

### 4.8. `budgets`

| Cột | Kiểu | Null | Mặc định | Ghi chú |
|---|---|---|---|---|
| `id` | `BIGINT` identity | N | | PK |
| `user_id` | `BIGINT` | N | | FK → `users.id` `ON DELETE CASCADE` |
| `name` | `VARCHAR(100)` | N | | |
| `category_id` | `BIGINT` | Y | | `NULL` = ngân sách tổng |
| `amount` | `NUMERIC(19,2)` | N | | `CHECK (amount > 0 AND amount = TRUNC(amount))` |
| `period` | `VARCHAR(16)` | N | | `BudgetPeriod` |
| `start_date` | `DATE` | N | | Kỳ đầu tiên là kỳ chứa ngày này, chỉ tính khoản chi từ ngày này |
| `end_date` | `DATE` | Y | | Bắt buộc với `CUSTOM` |
| `version` | `BIGINT` | N | `0` | |
| `created_at`, `updated_at` | `TIMESTAMPTZ` | N | `now()` | |

- FK kép `(user_id, category_id) → categories (user_id, id)` `ON DELETE NO ACTION`. Service kiểm tra danh mục là loại `EXPENSE`.
- `CHECK (period <> 'CUSTOM' OR end_date IS NOT NULL)`.
- `CHECK (end_date IS NULL OR end_date >= start_date)`.
- Unique một phần (A27, §9.6). Ngân sách bị xoá là xoá cứng, nên mọi dòng còn lại đều tính là "đang hoạt động":
  - `uq_budgets_category_period`: `(user_id, category_id, period) WHERE category_id IS NOT NULL AND period <> 'CUSTOM'`.
  - `uq_budgets_total_period`: `(user_id, period) WHERE category_id IS NULL AND period <> 'CUSTOM'`.
  - Ngân sách `CUSTOM` không bị ràng buộc này.
  - Hệ quả (đã chấp nhận): một danh mục không thể có hai ngân sách tháng nối tiếp nhau; muốn đổi mức thì sửa ngân sách hiện có.
- Kỳ căn theo lịch: tuần thứ Hai–Chủ nhật, tháng dương lịch, năm dương lịch.
- Sửa `amount` áp dụng cho cả các kỳ trước khi xem lại (A12 tính trực tiếp, không lưu snapshot). Đây là hạn chế đã biết.
- Index `(user_id)`.

### 4.9. `savings_goals`

| Cột | Kiểu | Null | Mặc định | Ghi chú |
|---|---|---|---|---|
| `id` | `BIGINT` identity | N | | PK |
| `user_id` | `BIGINT` | N | | FK → `users.id` `ON DELETE CASCADE` |
| `wallet_id` | `BIGINT` | N | | Ví `SAVINGS` gắn với mục tiêu |
| `name` | `VARCHAR(100)` | N | | |
| `description` | `VARCHAR(500)` | Y | | |
| `target_amount` | `NUMERIC(19,2)` | N | | `CHECK (target_amount > 0 AND target_amount = TRUNC(target_amount))` |
| `start_date` | `DATE` | N | | |
| `target_date` | `DATE` | Y | | `CHECK (target_date IS NULL OR target_date >= start_date)` |
| `status` | `VARCHAR(16)` | N | `'IN_PROGRESS'` | `GoalStatus` |
| `completed_at` | `TIMESTAMPTZ` | Y | | |
| `version` | `BIGINT` | N | `0` | |
| `created_at`, `updated_at` | `TIMESTAMPTZ` | N | `now()` | |

- FK kép `(user_id, wallet_id) → wallets (user_id, id)` `ON DELETE NO ACTION`: không xoá được ví đang gắn mục tiêu.
- Unique `wallet_id` (mỗi ví gắn tối đa một mục tiêu) và `(user_id, id)`.
- `CHECK ((status = 'COMPLETED') = (completed_at IS NOT NULL))`.
- Service đảm bảo ví có `type = 'SAVINGS'`. Không có cột `current_amount`; số tiền hiện tại = `wallets.current_balance` (A13).
- Index `(user_id, status)`.

### 4.10. `goal_contributions`

| Cột | Kiểu | Null | Mặc định | Ghi chú |
|---|---|---|---|---|
| `id` | `BIGINT` identity | N | | PK |
| `user_id` | `BIGINT` | N | | |
| `goal_id` | `BIGINT` | N | | |
| `transaction_id` | `BIGINT` | N | | Giao dịch `TRANSFER` tương ứng |
| `direction` | `VARCHAR(16)` | N | | `ContributionDirection` |
| `amount` | `NUMERIC(19,2)` | N | | Luôn dương, bằng `transactions.amount` |
| `contribution_date` | `DATE` | N | | Bằng `transactions.transaction_date` |
| `deleted_at` | `TIMESTAMPTZ` | Y | | Đi theo `transactions.deleted_at` |
| `created_at`, `updated_at` | `TIMESTAMPTZ` | N | `now()` | |

- FK kép `(user_id, goal_id) → savings_goals (user_id, id)` `ON DELETE CASCADE`: xoá mục tiêu thì xoá lịch sử góp, giao dịch `TRANSFER` vẫn còn.
- FK kép `(user_id, transaction_id) → transactions (user_id, id)` `ON DELETE CASCADE`: xoá vĩnh viễn giao dịch thì xoá bản ghi góp.
- `CHECK (amount > 0 AND amount = TRUNC(amount))`.
- Unique `(transaction_id, goal_id)`. Một `TRANSFER` giữa ví tiết kiệm của hai mục tiêu sinh hai bản ghi: `WITHDRAWAL` ở mục tiêu nguồn, `DEPOSIT` ở mục tiêu đích.
- Không có `client_request_id`: chống gửi lặp nằm trên `transactions` (PRD §21.2, A34).
- Index `(goal_id, contribution_date DESC) WHERE deleted_at IS NULL`.

### 4.11. `recurring_transactions`

| Cột | Kiểu | Null | Mặc định | Ghi chú |
|---|---|---|---|---|
| `id` | `BIGINT` identity | N | | PK |
| `user_id` | `BIGINT` | N | | FK → `users.id` `ON DELETE CASCADE` |
| `name` | `VARCHAR(100)` | N | | Dùng làm `title` của giao dịch sinh ra |
| `type` | `VARCHAR(16)` | N | | `RecurringTransactionType` |
| `amount` | `NUMERIC(19,2)` | N | | `CHECK (amount > 0 AND amount = TRUNC(amount))` |
| `wallet_id` | `BIGINT` | N | | |
| `to_wallet_id` | `BIGINT` | Y | | |
| `category_id` | `BIGINT` | Y | | |
| `note` | `VARCHAR(1000)` | Y | | |
| `frequency` | `VARCHAR(16)` | N | | `RecurringFrequency` |
| `mode` | `VARCHAR(16)` | N | | `RecurringMode` |
| `start_date` | `DATE` | N | | Mốc tính lịch; ngày trong tháng/năm lấy từ đây |
| `end_date` | `DATE` | Y | | |
| `next_run_date` | `DATE` | Y | | `NULL` khi `ENDED` |
| `status` | `VARCHAR(16)` | N | `'ACTIVE'` | `RecurringStatus` |
| `version` | `BIGINT` | N | `0` | |
| `created_at`, `updated_at` | `TIMESTAMPTZ` | N | `now()` | |

- FK kép giống `transactions`: `(user_id, wallet_id)`, `(user_id, to_wallet_id)` → `wallets` `ON DELETE NO ACTION`; `(user_id, category_id, type)` → `categories (user_id, id, type)` `ON DELETE NO ACTION`.
- Unique `(user_id, id)`.
- `CHECK` hình dạng: như `transactions` nhưng không có nhánh `ADJUSTMENT`.
- `CHECK (end_date IS NULL OR end_date >= start_date)`.
- `CHECK ((status = 'ENDED') = (next_run_date IS NULL))`.
- Lịch: kỳ thứ `k` = `start_date + k × chu kỳ`, luôn tính từ `start_date` (không cộng dồn) để ngày 31 rơi về cuối tháng ngắn rồi quay lại ngày 31 ở tháng dài. Java `LocalDate.plusMonths/plusYears` tự đưa về ngày cuối tháng (29/02 → 28/02 ở năm không nhuận).
- Index `ix_recurring_due (next_run_date) WHERE status = 'ACTIVE'` cho bộ lập lịch; `(user_id)`; `(wallet_id)`, `(to_wallet_id)`, `(category_id)` để kiểm tra khi xoá ví, danh mục.

### 4.12. `recurring_execution_logs`

| Cột | Kiểu | Null | Mặc định | Ghi chú |
|---|---|---|---|---|
| `id` | `BIGINT` identity | N | | PK |
| `user_id` | `BIGINT` | N | | |
| `recurring_transaction_id` | `BIGINT` | N | | |
| `scheduled_date` | `DATE` | N | | Ngày dự kiến của kỳ |
| `status` | `VARCHAR(24)` | N | | `ExecutionStatus` |
| `transaction_id` | `BIGINT` | Y | | Có khi `COMPLETED` |
| `amount` | `NUMERIC(19,2)` | N | | Số tiền thực tế (có thể khác quy tắc khi xác nhận) |
| `expires_on` | `DATE` | Y | | Chỉ với kỳ `CONFIRM`: `min(kỳ kế tiếp, scheduled_date + 7 ngày)`; kỳ cuối cùng không có kỳ kế tiếp nên là 7 ngày |
| `failure_reason` | `VARCHAR(500)` | Y | | Bắt buộc khi `FAILED` |
| `processed_at` | `TIMESTAMPTZ` | Y | | Thời điểm chuyển sang trạng thái cuối |
| `created_at`, `updated_at` | `TIMESTAMPTZ` | N | `now()` | |

- FK kép `(user_id, recurring_transaction_id) → recurring_transactions (user_id, id)` `ON DELETE CASCADE`.
- FK `transaction_id → transactions.id` `ON DELETE SET NULL` (FK đơn vì cần `SET NULL`).
- Unique `uq_execution_rule_date (recurring_transaction_id, scheduled_date)` (A14, §21.2).
- Ràng buộc:
  - `CHECK (amount > 0 AND amount = TRUNC(amount))`.
  - `CHECK (status <> 'FAILED' OR failure_reason IS NOT NULL)`.
  - `CHECK (status <> 'PENDING_CONFIRMATION' OR expires_on IS NOT NULL)`.
  - Không có `CHECK` "`COMPLETED` phải có `transaction_id`" vì job xoá vĩnh viễn giao dịch sẽ đặt nó về `NULL`.
- Index `ix_execution_pending (expires_on) WHERE status = 'PENDING_CONFIRMATION'`; `(transaction_id)`. Danh sách theo quy tắc dùng index của `uq_execution_rule_date`.

### 4.13. `notifications`

| Cột | Kiểu | Null | Mặc định | Ghi chú |
|---|---|---|---|---|
| `id` | `BIGINT` identity | N | | PK |
| `user_id` | `BIGINT` | N | | FK → `users.id` `ON DELETE CASCADE` |
| `type` | `VARCHAR(40)` | N | | `NotificationType` |
| `title` | `VARCHAR(150)` | N | | |
| `body` | `VARCHAR(1000)` | N | | |
| `link` | `VARCHAR(255)` | Y | | Đường dẫn trong app, ví dụ `/budgets/12` |
| `is_read` | `BOOLEAN` | N | `false` | |
| `read_at` | `TIMESTAMPTZ` | Y | | |
| `dedup_key` | `VARCHAR(150)` | Y | | Khoá chống thông báo trùng |
| `created_at`, `updated_at` | `TIMESTAMPTZ` | N | `now()` | |

- Unique `uq_notifications_dedup (user_id, dedup_key) WHERE dedup_key IS NOT NULL`. Ghi bằng `INSERT ... ON CONFLICT (user_id, dedup_key) WHERE dedup_key IS NOT NULL DO NOTHING`; phải lặp lại điều kiện `WHERE` thì PostgreSQL mới nhận ra index một phần.
- Mẫu `dedup_key`:
  - `budget:{budgetId}:{periodStart}:NEAR_LIMIT` và `budget:{budgetId}:{periodStart}:EXCEEDED`
  - `goal-completed:{goalId}`
  - `recurring-upcoming:{ruleId}:{scheduledDate}`
  - `recurring-pending:{executionId}`, `recurring-expired:{executionId}`, `recurring-failed:{executionId}`
  - Thông báo tài khoản: `NULL`.
- Check: `type` thuộc `NotificationType`; `is_read = (read_at IS NOT NULL)`.
- Index `(user_id, created_at DESC, id DESC)` và `(user_id) WHERE is_read = false` (đếm số chưa đọc).

### 4.14. `spring_session`, `spring_session_attributes`

Dùng đúng DDL chuẩn cho PostgreSQL của Spring Session JDBC (`org/springframework/session/jdbc/schema-postgresql.sql`), tạo bằng Flyway thay vì `spring.session.jdbc.initialize-schema`. Có index `PRINCIPAL_NAME` để huỷ mọi session của người dùng khi đổi hoặc đặt lại mật khẩu.

---

## 5. Tổng hợp quy tắc `ON DELETE`

| Quan hệ | Hành vi | Lý do |
|---|---|---|
| `users` → mọi bảng con | `CASCADE` | MVP chưa có tính năng xoá tài khoản; giữ để dọn dữ liệu test |
| `transactions` → `wallets`, `categories` | `NO ACTION` | Xoá ví/danh mục phải qua service, kiểm tra trước (A8, §7.5) |
| `ledger_entries` → `transactions` | `CASCADE` | Bút toán sống theo giao dịch |
| `ledger_entries` → `wallets` | `NO ACTION` | |
| `budgets` → `categories` | `NO ACTION` | Xoá danh mục đang có ngân sách bị chặn (`CATEGORY_IN_USE`) |
| `savings_goals` → `wallets` | `NO ACTION` | Xoá ví đang gắn mục tiêu bị chặn (`WALLET_LINKED_TO_GOAL`) |
| `goal_contributions` → `savings_goals` | `CASCADE` | Xoá mục tiêu không động đến tiền (§10.6) |
| `goal_contributions` → `transactions` | `CASCADE` | Chỉ xảy ra khi xoá vĩnh viễn |
| `recurring_transactions` → `wallets`, `categories` | `NO ACTION` | Xoá ví/danh mục đang có quy tắc định kỳ bị chặn |
| `recurring_execution_logs` → `recurring_transactions` | `CASCADE` | Xoá quy tắc thì xoá lịch sử thực hiện |
| `recurring_execution_logs.transaction_id` | `SET NULL` | |
| `transactions.recurring_transaction_id` | `SET NULL` | Giao dịch đã tạo vẫn giữ nguyên |

Xoá ví (A8, A26), thứ tự trong một transaction: kiểm tra không có giao dịch chưa xoá ngoài số dư đầu kỳ, không gắn mục tiêu, không có quy tắc định kỳ → xoá cứng các giao dịch đã xoá mềm và giao dịch số dư đầu kỳ của ví (bút toán theo `CASCADE`) → xoá ví.

---

## 6. Truy vấn quan trọng và index phục vụ

Mọi truy vấn có `user_id = :userId` và `deleted_at IS NULL` cho `transactions`. Khoảng ngày `[:from, :to]` đã được backend quy đổi theo `Asia/Ho_Chi_Minh`.

**6.1. Tổng số dư (thẻ Dashboard)**: `wallets (user_id, status)`

```sql
SELECT COALESCE(SUM(current_balance), 0)
FROM wallets
WHERE user_id = :userId AND status = 'ACTIVE';
```

**6.2. Tổng thu, tổng chi trong kỳ**: `ix_tx_user_type_date`

```sql
SELECT type, COALESCE(SUM(amount), 0) AS total
FROM transactions
WHERE user_id = :userId AND deleted_at IS NULL
  AND type IN ('INCOME', 'EXPENSE')
  AND transaction_date BETWEEN :from AND :to
  AND (:walletId IS NULL OR wallet_id = :walletId)
GROUP BY type;
```

**6.3. Chi tiêu theo danh mục**: `ix_tx_user_type_date`

```sql
SELECT c.id, c.name, c.color, c.icon, SUM(t.amount) AS total
FROM transactions t
JOIN categories c ON c.id = t.category_id
WHERE t.user_id = :userId AND t.deleted_at IS NULL
  AND t.type = 'EXPENSE'
  AND t.transaction_date BETWEEN :from AND :to
GROUP BY c.id, c.name, c.color, c.icon
ORDER BY total DESC;
```

**6.4. Thu/chi theo ngày hoặc tháng (biểu đồ, báo cáo tháng/năm)**

```sql
SELECT date_trunc(:bucket, transaction_date)::date AS bucket, type, SUM(amount) AS total
FROM transactions
WHERE user_id = :userId AND deleted_at IS NULL
  AND type IN ('INCOME', 'EXPENSE')
  AND transaction_date BETWEEN :from AND :to
GROUP BY 1, 2
ORDER BY 1;
```

`:bucket` chỉ nhận `'day'`, `'week'`, `'month'` từ một enum ở backend; tuần của PostgreSQL bắt đầu thứ Hai, khớp A10.

**6.5. Mức dùng ngân sách của một kỳ**: `ix_tx_user_type_date`

```sql
SELECT COALESCE(SUM(amount), 0)
FROM transactions
WHERE user_id = :userId AND deleted_at IS NULL
  AND type = 'EXPENSE'
  AND transaction_date BETWEEN :periodStart AND :periodEnd
  AND (:categoryId IS NULL OR category_id = :categoryId);
```

Danh sách ngân sách và lịch sử kỳ tính trong một truy vấn để tránh N+1: các cặp (danh mục, kỳ) truyền vào bằng `unnest(...) WITH ORDINALITY`, mỗi cặp chạy truy vấn trên như một truy vấn con. Không dùng `LEFT JOIN`, vì khi bảng chưa được `VACUUM` PostgreSQL có thể đọc mọi khoản chi của người dùng cho từng cặp. Không gộp theo danh mục trên một khoảng chung, vì các ngân sách có kỳ khác nhau.

**6.6. Biến động số dư ví (báo cáo theo ví)**: `ledger_entries (wallet_id, entry_date)`

```sql
-- từng bút toán kèm số dư ngay sau đó; id bút toán đổi khi sửa giao dịch nên xếp theo id giao dịch
SELECT * FROM (
  SELECT transaction_id, entry_date, amount,
         SUM(amount) OVER (ORDER BY entry_date, transaction_id) AS balance
  FROM ledger_entries
  WHERE user_id = :userId AND wallet_id = :walletId AND entry_date <= :to) e
WHERE entry_date >= :from
ORDER BY entry_date, transaction_id
LIMIT :limit OFFSET :offset;
```

Số dư đầu kỳ, số dư cuối ngày và tổng theo loại cũng tính từ `ledger_entries` với cùng điều kiện ví.

**6.7. Đối soát sổ cái (job hằng ngày và integration test)**

```sql
SELECT w.id, w.current_balance, COALESCE(SUM(l.amount), 0) AS ledger_sum
FROM wallets w
LEFT JOIN ledger_entries l ON l.wallet_id = w.id
GROUP BY w.id, w.current_balance
HAVING w.current_balance <> COALESCE(SUM(l.amount), 0);
```

Kết quả phải rỗng.

**6.8. Khoá ví trong sổ cái**

```sql
SELECT id, type, current_balance FROM wallets
WHERE user_id = :userId AND id IN (:walletIds)
ORDER BY id
FOR UPDATE;
```

**6.9. Lấy quy tắc định kỳ đến hạn**: `ix_recurring_due`

```sql
SELECT id FROM recurring_transactions
WHERE status = 'ACTIVE' AND next_run_date <= :today
  AND NOT (id = ANY(:skippedIds))   -- quy tắc lỗi bất ngờ trong lượt chạy này
ORDER BY next_run_date, id
LIMIT 1
FOR UPDATE SKIP LOCKED;
```

Mỗi lần lấy một quy tắc vì mỗi kỳ là một transaction riêng (`ARCHITECTURE.md` §7.3).

---

## 7. Kế hoạch migration Flyway

Thư mục `backend/src/main/resources/db/migration/`. Mỗi file chỉ thêm, không sửa file đã merge. Các file được tạo dần theo giai đoạn trong `DEVELOPMENT_ROADMAP.md`.

| File | Giai đoạn | Nội dung |
|---|---|---|
| `V1__spring_session.sql` | 1 | `spring_session`, `spring_session_attributes` và index theo DDL chuẩn |
| `V2__users_and_auth.sql` | 2 | `users`, `password_reset_tokens`, `user_preferences` (chưa có FK `default_wallet_id`) |
| `V3__wallets_and_categories.sql` | 2 | `wallets`, `categories` (đủ unique/check; cần ở giai đoạn 2 vì đăng ký tạo sẵn danh mục mặc định); `ALTER TABLE user_preferences ADD CONSTRAINT` FK kép `default_wallet_id` |
| `V4__transactions_and_ledger.sql` | 3 | `transactions` (chưa có FK `recurring_transaction_id`), `ledger_entries`, toàn bộ index §4.6–4.7 |
| `V5__budgets.sql` | 5 | `budgets` và hai unique index một phần |
| `V6__savings.sql` | 5 | `savings_goals`, `goal_contributions` |
| `V7__recurring.sql` | 6 | `recurring_transactions`, `recurring_execution_logs`; `ALTER TABLE transactions ADD CONSTRAINT fk_transactions_recurring` |
| `V8__notifications.sql` | 6 | `notifications` và index |

Số thứ tự migration cố định sau khi đã merge.

Test: một integration test chạy toàn bộ migration trên Testcontainers PostgreSQL và kiểm tra Hibernate `ddl-auto=validate` khớp entity.

---

## 8. Dữ liệu mặc định khi đăng ký

Theo A11, danh mục mặc định được **sao chép cho từng người dùng** khi đăng ký, trong cùng transaction với việc tạo `users` và `user_preferences`. Bộ mặc định nằm trong code (`category/service/DefaultCategories.java`), không có bảng mẫu dùng chung và không seed bằng Flyway.

Màu dùng bảng màu danh mục trong `UI_GUIDELINES.md` §6.3. Icon là tên icon lucide.

**Chi tiêu (`EXPENSE`)**

| Tên | Icon | Màu | `system_key` |
|---|---|---|---|
| Ăn uống | `utensils` | `#F97316` | |
| Di chuyển | `car` | `#0EA5E9` | |
| Mua sắm | `shopping-bag` | `#EC4899` | |
| Giải trí | `clapperboard` | `#8B5CF6` | |
| Nhà ở | `house` | `#14B8A6` | |
| Hoá đơn và tiện ích | `receipt` | `#EAB308` | |
| Sức khoẻ | `heart-pulse` | `#EF4444` | |
| Giáo dục | `graduation-cap` | `#6366F1` | |
| Chăm sóc cá nhân | `sparkles` | `#D946EF` | |
| Khác | `circle-ellipsis` | `#71717A` | `OTHER_EXPENSE` |

**Thu nhập (`INCOME`)**

| Tên | Icon | Màu | `system_key` |
|---|---|---|---|
| Lương | `wallet` | `#16A34A` | |
| Thưởng | `gift` | `#F59E0B` | |
| Làm tự do | `laptop` | `#0EA5E9` | |
| Kinh doanh | `store` | `#8B5CF6` | |
| Thu nhập đầu tư | `trending-up` | `#14B8A6` | |
| Quà tặng | `heart-handshake` | `#EC4899` | |
| Khác | `circle-ellipsis` | `#71717A` | `OTHER_INCOME` |

Mọi dòng có `is_default = true`, `status = 'ACTIVE'`.

Tuỳ chọn mặc định: một dòng `user_preferences` với các giá trị mặc định ở §4.2.

Dữ liệu mẫu cho môi trường phát triển (nếu cần) nằm trong profile `local`, không bao giờ chạy ở production (PRD §24).

---

## 9. Điểm đã duyệt (22/12/2026)

1. `transaction_date` không được ở tương lai so với hôm nay theo giờ Việt Nam.
2. Danh mục mặc định nằm trong code, không seed bằng Flyway.
3. Xoá ví bị chặn khi còn quy tắc định kỳ dùng ví đó; xoá danh mục bị chặn khi còn ngân sách hoặc quy tắc định kỳ dùng nó.
4. PostgreSQL 17, khoá chính `BIGINT` identity.
5. Giới hạn độ dài các cột chuỗi (tên 100, ghi chú 1000…).
