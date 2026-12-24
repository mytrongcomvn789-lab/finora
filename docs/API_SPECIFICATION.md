# Finora: Đặc tả API

> Nguồn: `docs/PRD.md` §25 và Phụ lục A. Tên bảng, cột, enum lấy từ `docs/DATABASE.md`.
> Các giả định trong tài liệu này đã được product owner duyệt ngày 22/12/2026 (PRD Phụ lục A, A30–A39).

---

## 1. Quy ước chung

### 1.1. Đường dẫn và định dạng

- Gốc: `/api/v1`. Trình duyệt gọi `https://<domain-frontend>/api/v1/...`; Next.js rewrite sang backend (xem `ARCHITECTURE.md` §5).
- Request và response dùng `application/json; charset=utf-8`, trừ upload ảnh đại diện (`multipart/form-data`) và xuất file.
- Tên trường JSON dạng `camelCase`. Trường không có giá trị trả `null`, không bỏ khỏi JSON.
- Mọi DTO là Java `record`. Không trả entity.

### 1.2. Tiền

- Tiền là **chuỗi** có đúng 2 chữ số thập phân: `"1250000.00"`; số âm có dấu `-`: `"-50000.00"`.
- Đầu vào chấp nhận `"1250000"` hoặc `"1250000.00"`. Regex: `^-?\d{1,17}(\.0{1,2})?$` (VND không có phần lẻ). Sai định dạng → `400 VALIDATION_FAILED`.
- Backend parse thành `BigDecimal`; frontend không tính toán, chỉ định dạng hiển thị.

### 1.3. Ngày và thời điểm

- Ngày nghiệp vụ: `"2026-12-21"` (ISO-8601 `yyyy-MM-dd`), hiểu theo giờ `Asia/Ho_Chi_Minh`. Năm phải từ 1 đến 9999.
- Thời điểm: ISO-8601 có offset Việt Nam, ví dụ `"2026-12-21T09:15:00+07:00"`.
- Tham số khoảng ngày `from`, `to` đều **bao gồm** hai đầu. `from > to` → `400 VALIDATION_FAILED`.

### 1.4. Phân trang, lọc, sắp xếp

- Các danh sách có thể dài có phân trang: giao dịch, thông báo, lịch sử góp/rút, lịch sử thực hiện định kỳ.
- Danh sách có kích thước nhỏ theo từng người dùng trả mảng đầy đủ, không phân trang: ví, danh mục, ngân sách, mục tiêu, quy tắc định kỳ.
- Tham số: `page` (bắt đầu từ 0, mặc định 0, tối đa 1.000.000), `size` (mặc định 20, tối đa 100), `sort=<field>,<asc|desc>` (lặp được). Trường sắp xếp phải nằm trong danh sách cho phép của endpoint; trường lạ → `400 VALIDATION_FAILED`.
- Response phân trang:

```json
{
  "items": [],
  "page": 0,
  "size": 20,
  "totalElements": 135,
  "totalPages": 7
}
```

- Tham số lọc nhiều giá trị lặp tên: `?type=INCOME&type=EXPENSE`.

### 1.5. Xác thực, CSRF và phân quyền

- Xác thực bằng cookie session `FINORA_SESSION` (HttpOnly, `SameSite=Lax`, `Secure` ở production).
- Mọi endpoint yêu cầu đăng nhập, trừ: `GET /auth/csrf`, `POST /auth/register`, `POST /auth/login`, `POST /auth/forgot-password`, `POST /auth/reset-password`.
- CSRF: backend đặt cookie `XSRF-TOKEN` (không HttpOnly). Mọi request `POST`/`PUT`/`PATCH`/`DELETE` (kể cả login, register) phải gửi header `X-XSRF-TOKEN` bằng giá trị cookie đó. Sai hoặc thiếu → `403 CSRF_INVALID`. `lib/api-client.ts` tự làm việc này.
- Quy tắc phân quyền chung cho mọi endpoint có `{id}`: tài nguyên phải thuộc người dùng trong session. Không thuộc hoặc không tồn tại → `404 NOT_FOUND` (không trả 403, để không lộ sự tồn tại). Các tham chiếu trong body (`walletId`, `categoryId`...) cũng vậy: không thuộc người dùng → `404 NOT_FOUND` kèm `field`.
- Không endpoint nào nhận `userId` từ client.

### 1.6. `clientRequestId` (chống gửi lặp)

- Bắt buộc ở: `POST /transactions`, `POST /wallets/{id}/adjustments`, `POST /savings-goals/{id}/contributions`, `POST /savings-goals/{id}/withdrawals`.
- Kiểu UUID, client sinh một lần cho mỗi lần mở form (không sinh lại khi bấm gửi lại).
- Nếu `(user, clientRequestId)` đã tồn tại: trả `200 OK` với bản ghi đã tạo (kể cả khi bản ghi đó đã bị xoá mềm, khi đó `deletedAt` khác `null`) và header `Idempotent-Replay: true`, không tạo bản ghi mới, không so sánh payload. Lần tạo đầu trả `201 Created`.

### 1.7. Khoá lạc quan

Các DTO của ví, giao dịch, ngân sách, mục tiêu, quy tắc định kỳ có trường `version`. Request `PUT` phải gửi lại `version` đã đọc. Không khớp → `409 CONCURRENT_MODIFICATION`, frontend tải lại dữ liệu và báo người dùng.

### 1.8. Rate limit

| Endpoint | Giới hạn |
|---|---|
| `POST /auth/login` | 5 lần/phút theo (IP + email); 30 lần/giờ theo IP |
| `POST /auth/register` | 5 lần/giờ theo IP |
| `POST /auth/forgot-password` | 3 lần/giờ theo email; 10 lần/giờ theo IP |
| `POST /auth/reset-password` | 10 lần/giờ theo IP |
| `PUT /users/me/password` | 10 lần/giờ theo người dùng |
| `GET /reports/export` | 10 lần/phút theo người dùng |

Vượt → `429 RATE_LIMITED` kèm header `Retry-After` (giây).

---

## 2. Mẫu lỗi và mã lỗi

### 2.1. `ProblemDetail` (RFC 9457)

```json
{
  "type": "urn:finora:problem:savings-balance-negative",
  "title": "Ví tiết kiệm không được âm",
  "status": 422,
  "detail": "Thao tác này làm số dư ví \"Quỹ du lịch\" xuống dưới 0 ₫.",
  "instance": "/api/v1/transactions/381",
  "code": "SAVINGS_BALANCE_NEGATIVE",
  "errors": [],
  "traceId": "6f1c2b9a8e7d4c3b"
}
```

- `code`: mã lỗi nghiệp vụ, frontend dựa vào đây để xử lý. `type` là `urn:finora:problem:` + `code` dạng kebab-case.
- `title`, `detail`: tiếng Việt, hiển thị được cho người dùng.
- `errors`: lỗi theo trường, dùng cho `VALIDATION_FAILED` và các lỗi gắn với một trường:

```json
"errors": [
  { "field": "amount", "code": "INVALID_MONEY", "message": "Số tiền không hợp lệ" },
  { "field": "confirmPassword", "code": "PASSWORD_CONFIRMATION_MISMATCH", "message": "Mật khẩu xác nhận không khớp" }
]
```

- `code` trong `errors`: tên annotation Bean Validation dạng `UPPER_SNAKE` (`NOT_BLANK`, `SIZE`...), hoặc `INVALID_MONEY` (sai định dạng tiền), `INVALID_FORMAT` (sai kiểu dữ liệu).
- `traceId`: trùng với `traceId` trong log.
- Lỗi 500 không bao giờ trả stack trace hay thông điệp nội bộ.

### 2.2. Quy ước mã HTTP

| Mã | Khi nào |
|---|---|
| `400` | Dữ liệu sai định dạng, sai Bean Validation |
| `401` | Chưa đăng nhập, sai thông tin đăng nhập |
| `403` | CSRF sai |
| `404` | Không tồn tại hoặc không thuộc người dùng |
| `405`, `415` | Sai method, sai `Content-Type` |
| `409` | Xung đột trạng thái (trùng, đang được dùng, sai `version`) |
| `413` | File quá lớn |
| `422` | Vi phạm quy tắc nghiệp vụ |
| `429` | Vượt rate limit |
| `500` | Lỗi không lường trước |

### 2.3. Bảng mã lỗi nghiệp vụ

| `code` | HTTP | Ý nghĩa |
|---|---|---|
| `VALIDATION_FAILED` | 400 | Dữ liệu đầu vào không hợp lệ, chi tiết trong `errors`. Giá trị database không lưu được (ký tự rỗng U+0000, số tiền làm số dư vượt `NUMERIC(19,2)`) thì `errors` rỗng, lý do ở `detail` |
| `UNAUTHENTICATED` | 401 | Chưa đăng nhập hoặc session hết hạn |
| `INVALID_CREDENTIALS` | 401 | Email hoặc mật khẩu không đúng (không nói rõ cái nào) |
| `CSRF_INVALID` | 403 | Thiếu hoặc sai CSRF token |
| `NOT_FOUND` | 404 | Tài nguyên không tồn tại hoặc không thuộc người dùng |
| `METHOD_NOT_ALLOWED` | 405 | Đường dẫn không hỗ trợ method này |
| `UNSUPPORTED_MEDIA_TYPE` | 415 | `Content-Type` không được hỗ trợ |
| `CONCURRENT_MODIFICATION` | 409 | `version` không khớp |
| `RATE_LIMITED` | 429 | Quá nhiều yêu cầu |
| `INTERNAL_ERROR` | 500 | Lỗi hệ thống |
| `EMAIL_ALREADY_USED` | 409 | Email đã được đăng ký |
| `INVALID_RESET_TOKEN` | 400 | Liên kết đặt lại mật khẩu sai, hết hạn hoặc đã dùng |
| `CURRENT_PASSWORD_INCORRECT` | 422 | Mật khẩu hiện tại không đúng |
| `AVATAR_INVALID_FORMAT` | 400 | Ảnh không phải JPG/PNG/WebP (kiểm tra cả nội dung file) |
| `AVATAR_TOO_LARGE` | 413 | Ảnh lớn hơn 2 MB |
| `WALLET_ARCHIVED` | 422 | Ví đã lưu trữ, không dùng cho giao dịch mới |
| `WALLET_HAS_TRANSACTIONS` | 409 | Ví đã có giao dịch, chỉ lưu trữ được |
| `WALLET_LINKED_TO_GOAL` | 409 | Ví đang gắn mục tiêu tiết kiệm |
| `WALLET_IN_USE_BY_RECURRING` | 409 | Ví đang được quy tắc định kỳ dùng |
| `WALLET_TYPE_CHANGE_NOT_ALLOWED` | 409 | Không đổi loại ví sang/khỏi `SAVINGS` khi đang gắn mục tiêu |
| `SAVINGS_BALANCE_NEGATIVE` | 422 | Thao tác làm ví `SAVINGS` âm (A23) |
| `ADJUSTMENT_NO_DIFFERENCE` | 422 | Số dư thực tế bằng số dư hiện tại |
| `CATEGORY_ARCHIVED` | 422 | Danh mục đã lưu trữ, không dùng cho giao dịch mới |
| `CATEGORY_TYPE_MISMATCH` | 422 | Loại danh mục không khớp loại giao dịch/ngân sách |
| `CATEGORY_HAS_TRANSACTIONS` | 409 | Danh mục đã có giao dịch, chỉ lưu trữ được |
| `CATEGORY_IN_USE` | 409 | Danh mục đang dùng trong ngân sách hoặc quy tắc định kỳ |
| `CATEGORY_SYSTEM_LOCKED` | 409 | Danh mục "Khác" không xoá/lưu trữ được |
| `CATEGORY_NAME_DUPLICATE` | 409 | Trùng tên danh mục cùng loại |
| `CATEGORY_TYPE_CHANGE_NOT_ALLOWED` | 409 | Danh mục đã được dùng, không đổi loại được |
| `TRANSFER_SAME_WALLET` | 422 | Ví nguồn trùng ví đích |
| `TRANSACTION_TYPE_NOT_ALLOWED` | 422 | Tạo/đổi sang `ADJUSTMENT` qua API giao dịch |
| `TRANSACTION_DATE_IN_FUTURE` | 422 | Ngày giao dịch sau hôm nay |
| `OPENING_BALANCE_MANAGED_BY_WALLET` | 409 | Giao dịch số dư đầu kỳ chỉ sửa qua API ví |
| `TRANSACTION_NOT_DELETED` | 409 | Hoàn tác giao dịch chưa bị xoá |
| `BUDGET_DUPLICATE` | 409 | Đã có ngân sách cùng danh mục (hoặc tổng) và loại kỳ |
| `GOAL_CANCELLED` | 422 | Mục tiêu đã huỷ, không góp/rút qua màn Mục tiêu |
| `SAVINGS_WALLET_ALREADY_LINKED` | 409 | Ví tiết kiệm đã gắn mục tiêu khác |
| `WALLET_NOT_SAVINGS` | 422 | Ví được chọn không phải loại `SAVINGS` |
| `CONTRIBUTION_WALLET_INVALID` | 422 | Ví nguồn/đích của góp/rút trùng với ví của mục tiêu |
| `RECURRING_NOT_ACTIVE` | 409 | Quy tắc không ở trạng thái phù hợp (ví dụ tạm dừng quy tắc đã kết thúc) |
| `RECURRING_START_IN_PAST` | 422 | Ngày bắt đầu trước hôm nay |
| `EXECUTION_NOT_PENDING` | 409 | Kỳ không còn ở trạng thái chờ xác nhận |
| `REPORT_RANGE_TOO_LARGE` | 422 | Khoảng thời gian báo cáo/xuất file quá dài |
| `EXPORT_IN_PROGRESS` | 409 | Người dùng đang xuất một file khác |

---

## 3. Xác thực: `/auth`

### 3.1. `GET /auth/csrf`

Bổ sung so với PRD §25: đảm bảo trình duyệt có cookie `XSRF-TOKEN` trước request ghi đầu tiên. Công khai.

- Response `204 No Content`, kèm `Set-Cookie: XSRF-TOKEN=...`.

### 3.2. `POST /auth/register`

Công khai. Tạo người dùng, `user_preferences` mặc định và bộ danh mục mặc định trong một transaction, sau đó đăng nhập luôn (tạo session).

Request `RegisterRequest`:

| Trường | Kiểu | Quy tắc |
|---|---|---|
| `fullName` | string | bắt buộc, cắt khoảng trắng, 1–100 ký tự |
| `email` | string | bắt buộc, định dạng email (chỉ ký tự ASCII, tên miền có dấu chấm), tối đa 254, chuẩn hoá chữ thường |
| `password` | string | bắt buộc, tối thiểu 8 ký tự, tối đa 72 byte UTF-8 (giới hạn của BCrypt) |
| `confirmPassword` | string | bắt buộc, bằng `password` (`PASSWORD_CONFIRMATION_MISMATCH` trong `errors`) |

```json
{ "fullName": "Nguyễn Văn An", "email": "an@example.com", "password": "matkhau123", "confirmPassword": "matkhau123" }
```

Response `201 Created` → `CurrentUserResponse` (xem §3.5).

Lỗi: `400 VALIDATION_FAILED`, `409 EMAIL_ALREADY_USED`, `429 RATE_LIMITED`.

### 3.3. `POST /auth/login`

Công khai. Đổi session id sau khi đăng nhập (chống session fixation).

Request `LoginRequest`: `email` (bắt buộc), `password` (bắt buộc).

Response `200 OK` → `CurrentUserResponse`.

Lỗi: `400 VALIDATION_FAILED`, `401 INVALID_CREDENTIALS` (giống nhau dù email không tồn tại hay sai mật khẩu; thời gian xử lý tương đương), `429 RATE_LIMITED`.

### 3.4. `POST /auth/logout`

Huỷ session ngay, xoá cookie. Response `204 No Content`. Gọi khi chưa đăng nhập vẫn trả `204`.

### 3.5. `GET /auth/me`

Response `200 OK` `CurrentUserResponse`:

```json
{
  "id": 42,
  "email": "an@example.com",
  "fullName": "Nguyễn Văn An",
  "initials": "NA",
  "avatarUrl": "https://<r2-presigned-url>",
  "createdAt": "2026-12-01T10:00:00+07:00"
}
```

- `avatarUrl`: URL presigned của R2, hết hạn sau 1 giờ; `null` nếu chưa có ảnh.
- `initials`: chữ cái đầu của từ đầu và từ cuối trong `fullName`, viết hoa.

Lỗi: `401 UNAUTHENTICATED`.

### 3.6. `POST /auth/forgot-password`

Công khai. Request: `email` (bắt buộc, định dạng email).

Response luôn `202 Accepted`, body rỗng, dù email có tồn tại hay không. Nếu tồn tại: vô hiệu token cũ, tạo token mới (32 byte ngẫu nhiên, Base64URL), lưu SHA-256, gửi email chứa `{APP_BASE_URL}/reset-password?token=...`, hạn 30 phút. Tìm email, tạo token và gửi mail đều chạy ở luồng nền sau khi đã trả response, để thời gian phản hồi như nhau; lỗi gửi mail chỉ ghi log.

Lỗi: `400 VALIDATION_FAILED`, `429 RATE_LIMITED`.

### 3.7. `POST /auth/reset-password`

Công khai. Request `ResetPasswordRequest`: `token` (bắt buộc), `newPassword` (quy tắc như `password` ở §3.2), `confirmPassword` (bằng `newPassword`).

Xử lý: tìm theo hash, kiểm tra chưa dùng và chưa hết hạn, đổi mật khẩu, đánh dấu `used_at`, huỷ **toàn bộ** session của người dùng, tạo thông báo `ACCOUNT_PASSWORD_RESET`. Không tự đăng nhập.

Response `204 No Content`.

Lỗi: `400 VALIDATION_FAILED`, `400 INVALID_RESET_TOKEN`, `429 RATE_LIMITED`.

---

## 4. Người dùng: `/users/me`

### 4.1. `PUT /users/me`

Request `UpdateProfileRequest`: `fullName` (bắt buộc, 1–100). Response `200` `CurrentUserResponse`.

### 4.2. `PUT /users/me/password`

Request `ChangePasswordRequest`: `currentPassword` (bắt buộc), `newPassword` (quy tắc như `password` ở §3.2, khác `currentPassword`, nếu trùng trả `PASSWORD_UNCHANGED` trong `errors`), `confirmPassword`.

Xử lý: kiểm tra mật khẩu hiện tại, đổi mật khẩu, huỷ mọi session khác (giữ session hiện tại), tạo thông báo `ACCOUNT_PASSWORD_CHANGED`.

Response `204`. Lỗi: `400 VALIDATION_FAILED`, `422 CURRENT_PASSWORD_INCORRECT`, `429 RATE_LIMITED`.

### 4.3. `POST /users/me/avatar`

`multipart/form-data`, trường `file`. Chấp nhận JPG/PNG/WebP, tối đa 2 MB. Kiểm tra magic bytes, không tin `Content-Type`. Lưu R2 với khoá `avatars/{userId}/{uuid}.{ext}`, xoá object cũ sau khi lưu thành công.

Response `200` `CurrentUserResponse`. Lỗi: `400 AVATAR_INVALID_FORMAT`, `413 AVATAR_TOO_LARGE`.

---

## 5. Ví: `/wallets`

`WalletResponse`:

```json
{
  "id": 7,
  "name": "Vietcombank",
  "type": "BANK",
  "description": "Tài khoản lương",
  "currency": "VND",
  "initialBalance": "5000000.00",
  "currentBalance": "12350000.00",
  "status": "ACTIVE",
  "linkedGoalId": null,
  "isNegative": false,
  "createdAt": "2026-12-01T10:00:00+07:00",
  "updatedAt": "2026-12-20T08:00:00+07:00",
  "archivedAt": null,
  "version": 3
}
```

`initialBalance` đọc từ giao dịch số dư đầu kỳ (`"0.00"` nếu không có).

### 5.1. `GET /wallets`

Tham số: `status` (`ACTIVE` mặc định, `ARCHIVED`, `ALL`), `type` (lặp được).

Response `200`:

```json
{ "items": [ { "...": "WalletResponse" } ], "totalBalance": "25350000.00" }
```

`totalBalance` = tổng `currentBalance` của các ví `ACTIVE` (không phụ thuộc bộ lọc), dùng chung service với Dashboard. Sắp xếp: `ACTIVE` trước, theo `createdAt`.

### 5.2. `POST /wallets`

Request `CreateWalletRequest`:

| Trường | Quy tắc |
|---|---|
| `name` | bắt buộc, 1–100 |
| `type` | bắt buộc, `WalletType` |
| `description` | tuỳ chọn, tối đa 500 |
| `initialBalance` | tiền, mặc định `"0"`; với `SAVINGS` phải ≥ 0 |

Xử lý: tạo ví; nếu `initialBalance ≠ 0` thì tạo giao dịch `ADJUSTMENT` `is_opening_balance = true`, tiêu đề "Số dư đầu kỳ", ngày = hôm nay, qua `LedgerService`.

Response `201` `WalletResponse`. Lỗi: `400`, `422 SAVINGS_BALANCE_NEGATIVE`.

### 5.3. `GET /wallets/{id}`

Response `200` `WalletResponse`. Lịch sử giao dịch của ví lấy qua `GET /transactions?walletId={id}`.

### 5.4. `PUT /wallets/{id}`

Request `UpdateWalletRequest`: `name`, `type`, `description`, `initialBalance`, `version`.

Quy tắc:

- Đổi `type`: được giữa `CASH`/`BANK`/`E_WALLET`/`OTHER`; không đổi sang hoặc khỏi `SAVINGS` khi ví đang gắn mục tiêu (`409 WALLET_TYPE_CHANGE_NOT_ALLOWED`); đổi sang `SAVINGS` yêu cầu `currentBalance ≥ 0` (`422 SAVINGS_BALANCE_NEGATIVE`).
- Đổi `initialBalance`: sửa giao dịch số dư đầu kỳ qua `LedgerService` (0 → x: tạo với ngày là ngày tạo ví; x → 0: xoá cứng; x → y: sửa, giữ ngày cũ). Áp dụng quy tắc ví tiết kiệm không âm. Lần đổi này cũng tăng `version` của ví.
- Ví đã lưu trữ vẫn sửa được tên, mô tả.

Response `200` `WalletResponse`. Lỗi: `400`, `404`, `409 CONCURRENT_MODIFICATION`, `409 WALLET_TYPE_CHANGE_NOT_ALLOWED`, `422 SAVINGS_BALANCE_NEGATIVE`.

### 5.5. `DELETE /wallets/{id}`

Chỉ xoá được khi: không có giao dịch chưa xoá nào (là ví nguồn hoặc ví đích) ngoài giao dịch số dư đầu kỳ, không gắn mục tiêu, không có quy tắc định kỳ dùng ví. Xoá cứng giao dịch đã xoá mềm và giao dịch số dư đầu kỳ của ví, rồi xoá ví (A8, A26). Nếu ví là `default_wallet_id` thì đặt lại `NULL`.

Response `204`. Lỗi: `404`, `409 WALLET_HAS_TRANSACTIONS`, `409 WALLET_LINKED_TO_GOAL`, `409 WALLET_IN_USE_BY_RECURRING`.

### 5.6. `POST /wallets/{id}/archive` và `POST /wallets/{id}/unarchive`

Đổi trạng thái; idempotent (lưu trữ ví đã lưu trữ vẫn trả `200`). Lưu trữ ví mặc định thì xoá `default_wallet_id`. Response `200` `WalletResponse`.

### 5.7. `POST /wallets/{id}/adjustments`

Điều chỉnh số dư theo số dư thực tế (§6.4).

Request `CreateAdjustmentRequest`:

| Trường | Quy tắc |
|---|---|
| `clientRequestId` | bắt buộc, UUID |
| `actualBalance` | bắt buộc, tiền; với `SAVINGS` phải ≥ 0 |
| `transactionDate` | tuỳ chọn, mặc định hôm nay; không ở tương lai |
| `note` | tuỳ chọn, tối đa 1000 |

Xử lý: khoá ví, tìm lại `clientRequestId` (đã có thì trả bản ghi cũ), tính `chênh lệch = actualBalance − currentBalance` dưới khoá; bằng 0 → `422 ADJUSTMENT_NO_DIFFERENCE`; khác 0 → tạo `ADJUSTMENT` tiêu đề "Điều chỉnh số dư".

Response `201` (hoặc `200` nếu gửi lặp) `TransactionResponse`. Lỗi: `400`, `404`, `422 WALLET_ARCHIVED`, `422 ADJUSTMENT_NO_DIFFERENCE`, `422 SAVINGS_BALANCE_NEGATIVE`.

---

## 6. Danh mục: `/categories`

`CategoryResponse`:

```json
{
  "id": 15,
  "name": "Ăn uống",
  "type": "EXPENSE",
  "icon": "utensils",
  "color": "#F97316",
  "description": null,
  "isDefault": true,
  "isSystem": false,
  "status": "ACTIVE",
  "createdAt": "2026-12-01T10:00:00+07:00",
  "updatedAt": "2026-12-01T10:00:00+07:00"
}
```

`isSystem` = `system_key IS NOT NULL` (danh mục "Khác").

### 6.1. `GET /categories`

Tham số: `type` (`INCOME`/`EXPENSE`), `status` (`ACTIVE` mặc định, `ARCHIVED`, `ALL`). Response `200`: mảng `CategoryResponse`, sắp xếp theo loại, danh mục hệ thống cuối cùng, còn lại theo tên.

### 6.2. `POST /categories`

Request `SaveCategoryRequest`: `name` (1–50), `type` (`CategoryType`), `icon` (trong danh sách cho phép), `color` (`#RRGGBB`), `description` (tối đa 255).

Response `201`. Lỗi: `400`, `409 CATEGORY_NAME_DUPLICATE`.

### 6.3. `GET /categories/{id}`

Response `200` `CategoryResponse`. Giao dịch theo danh mục lấy qua `GET /transactions?categoryId={id}`.

### 6.4. `PUT /categories/{id}`

Request `SaveCategoryRequest` (như khi tạo): `name`, `type`, `icon`, `color`, `description`.

- Đổi `type` chỉ khi danh mục chưa có giao dịch (kể cả đã xoá mềm), ngân sách hay quy tắc định kỳ nào dùng; danh mục hệ thống không đổi loại. Lỗi `409 CATEGORY_TYPE_CHANGE_NOT_ALLOWED`.
- Danh mục "Khác" vẫn đổi được tên, icon, màu (§7.5).

Response `200`. Lỗi: `400`, `404`, `409 CATEGORY_NAME_DUPLICATE`, `409 CATEGORY_TYPE_CHANGE_NOT_ALLOWED`.

### 6.5. `DELETE /categories/{id}`

Chặn khi: danh mục hệ thống (`409 CATEGORY_SYSTEM_LOCKED`), đã có giao dịch kể cả xoá mềm (`409 CATEGORY_HAS_TRANSACTIONS`), đang dùng trong ngân sách hoặc quy tắc định kỳ (`409 CATEGORY_IN_USE`). Response `204`.

### 6.6. `POST /categories/{id}/archive` và `POST /categories/{id}/unarchive`

Danh mục hệ thống không lưu trữ được (`409 CATEGORY_SYSTEM_LOCKED`). Idempotent. Response `200` `CategoryResponse`.

---

## 7. Giao dịch: `/transactions`

`TransactionResponse`:

```json
{
  "id": 381,
  "type": "TRANSFER",
  "wallet": { "id": 7, "name": "Vietcombank", "type": "BANK" },
  "toWallet": { "id": 12, "name": "Quỹ du lịch", "type": "SAVINGS" },
  "category": null,
  "amount": "2000000.00",
  "title": null,
  "displayTitle": "Góp tiết kiệm: Du lịch Đà Lạt",
  "note": null,
  "transactionDate": "2026-12-20",
  "isOpeningBalance": false,
  "recurringTransactionId": null,
  "goalLinks": [ { "goalId": 3, "goalName": "Du lịch Đà Lạt", "direction": "DEPOSIT" } ],
  "createdAt": "2026-12-20T08:00:00+07:00",
  "updatedAt": "2026-12-20T08:00:00+07:00",
  "deletedAt": null,
  "version": 0
}
```

- `category`: `{ "id", "name", "icon", "color", "status" }` hoặc `null`.
- `displayTitle`: `title` nếu có; không thì tên danh mục; với `TRANSFER` không có tiêu đề là "Chuyển tiền"; `ADJUSTMENT` là "Điều chỉnh số dư".
- `amount`: số dương với `INCOME`/`EXPENSE`/`TRANSFER`; có dấu với `ADJUSTMENT`. Dấu `+`/`−` khi hiển thị do frontend suy ra từ loại và ngữ cảnh ví.

### 7.1. `GET /transactions`

| Tham số | Ý nghĩa |
|---|---|
| `from`, `to` | khoảng `transactionDate` |
| `type` | lặp được, `TransactionType` |
| `walletId` | giao dịch có ví nguồn **hoặc** ví đích là ví này |
| `categoryId` | lặp được |
| `minAmount`, `maxAmount` | so với giá trị tuyệt đối của `amount` |
| `q` | từ khoá, tìm không phân biệt hoa thường trong `title` và `note`, 1–100 ký tự |
| `page`, `size`, `sort` | sắp xếp theo `transactionDate` (mặc định `desc`), `amount`, `createdAt`; luôn thêm `id desc` để ổn định |

Không bao giờ trả giao dịch đã xoá mềm. Response `200` dạng phân trang `TransactionResponse`.

### 7.2. `POST /transactions`

Request `CreateTransactionRequest`:

| Trường | Quy tắc |
|---|---|
| `clientRequestId` | bắt buộc, UUID |
| `type` | bắt buộc: `INCOME`, `EXPENSE`, `TRANSFER` (`ADJUSTMENT` → `422 TRANSACTION_TYPE_NOT_ALLOWED`) |
| `walletId` | bắt buộc; ví `ACTIVE` của người dùng |
| `toWalletId` | bắt buộc với `TRANSFER`, khác `walletId`; phải `null` với loại khác |
| `categoryId` | bắt buộc với `INCOME`/`EXPENSE`, cùng loại, `ACTIVE`; phải `null` với `TRANSFER` |
| `amount` | bắt buộc, tiền > 0 |
| `title` | tuỳ chọn, tối đa 100; chuỗi rỗng lưu thành `null` |
| `note` | tuỳ chọn, tối đa 1000 |
| `transactionDate` | bắt buộc, không ở tương lai |

```json
{
  "clientRequestId": "0b9a6d2e-3c1f-4f7a-9d4e-2a1b3c4d5e6f",
  "type": "EXPENSE",
  "walletId": 7,
  "categoryId": 15,
  "amount": "85000",
  "title": "Phở bò",
  "note": null,
  "transactionDate": "2026-12-21"
}
```

Xử lý: một transaction DB; `LedgerService` khoá ví theo thứ tự id, tạo bút toán, cập nhật số dư, kiểm tra ví `SAVINGS` không âm; nếu chạm ví tiết kiệm của mục tiêu thì tạo `goal_contributions`; phát sự kiện cho ngân sách/mục tiêu (xử lý sau commit).

Response `201` (hoặc `200` khi gửi lặp) `TransactionResponse`.

Lỗi: `400 VALIDATION_FAILED`, `404 NOT_FOUND` (ví/danh mục), `422 WALLET_ARCHIVED`, `422 CATEGORY_ARCHIVED`, `422 CATEGORY_TYPE_MISMATCH`, `422 TRANSFER_SAME_WALLET`, `422 TRANSACTION_TYPE_NOT_ALLOWED`, `422 TRANSACTION_DATE_IN_FUTURE`, `422 SAVINGS_BALANCE_NEGATIVE`.

Số dư ví thường âm **không** bị chặn (§8.6); frontend hiển thị cảnh báo dựa vào `currentBalance` sau khi tải lại ví.

### 7.3. `GET /transactions/{id}`

Response `200` `TransactionResponse`. Giao dịch đã xoá mềm → `404`.

### 7.4. `PUT /transactions/{id}`

Request `UpdateTransactionRequest`: giống `CreateTransactionRequest` nhưng không có `clientRequestId`, có thêm `version`.

Quy tắc (A6):

- Được đổi loại giữa `INCOME`/`EXPENSE`/`TRANSFER`, đổi ví, danh mục, số tiền, ngày.
- Giao dịch `ADJUSTMENT` chỉ sửa được `amount` (khác 0, có dấu), `transactionDate`, `title`, `note`; `type` phải giữ `ADJUSTMENT`, đổi `walletId` → `400 VALIDATION_FAILED`. Đổi từ/sang `ADJUSTMENT` → `422 TRANSACTION_TYPE_NOT_ALLOWED`.
- Giao dịch số dư đầu kỳ → `409 OPENING_BALANCE_MANAGED_BY_WALLET`.
- Ví/danh mục đã lưu trữ: được giữ nguyên ví/danh mục hiện tại; đổi **sang** ví/danh mục đã lưu trữ khác → `422 WALLET_ARCHIVED` / `CATEGORY_ARCHIVED`.
- `LedgerService` khoá hợp các ví cũ và mới theo thứ tự id, xoá bút toán cũ, tạo bút toán mới, cập nhật số dư, kiểm tra ví `SAVINGS`; đồng bộ `goal_contributions` (cập nhật, tạo, hoặc gỡ).

Response `200` `TransactionResponse`. Lỗi: như §7.2, thêm `409 CONCURRENT_MODIFICATION`, `409 OPENING_BALANCE_MANAGED_BY_WALLET`.

### 7.5. `DELETE /transactions/{id}`

Xoá mềm: xoá bút toán, cập nhật số dư, đặt `deleted_at` cho giao dịch và các `goal_contributions` liên quan. Chặn nếu làm ví `SAVINGS` âm (ví dụ xoá một lần góp). Giao dịch số dư đầu kỳ → `409 OPENING_BALANCE_MANAGED_BY_WALLET`.

Response `200`:

```json
{ "id": 381, "deletedAt": "2026-12-21T10:05:00+07:00", "undoAvailableUntil": "2026-12-21T10:05:10+07:00" }
```

`undoAvailableUntil` chỉ để UI hiển thị nút hoàn tác 10 giây; backend vẫn cho khôi phục tới khi giao dịch bị xoá vĩnh viễn (30 ngày).

Lỗi: `404`, `409 OPENING_BALANCE_MANAGED_BY_WALLET`, `422 SAVINGS_BALANCE_NEGATIVE`.

### 7.6. `POST /transactions/{id}/restore`

Hoàn tác xoá: tạo lại bút toán, cập nhật số dư, xoá `deleted_at` của giao dịch và `goal_contributions`. Được phép cả khi ví/danh mục đã lưu trữ (A26); vẫn chặn nếu làm ví `SAVINGS` âm. Tìm bản ghi bằng truy vấn riêng bỏ qua `@SQLRestriction`.

Response `200` `TransactionResponse`. Lỗi: `404` (không tồn tại hoặc đã xoá vĩnh viễn), `409 TRANSACTION_NOT_DELETED`, `422 SAVINGS_BALANCE_NEGATIVE`.

---

## 8. Ngân sách: `/budgets`

`BudgetResponse`:

```json
{
  "id": 5,
  "name": "Ăn uống tháng",
  "category": { "id": 15, "name": "Ăn uống", "icon": "utensils", "color": "#F97316", "status": "ACTIVE" },
  "amount": "4000000.00",
  "period": "MONTHLY",
  "startDate": "2026-11-01",
  "endDate": null,
  "isActive": true,
  "currentPeriod": {
    "periodStart": "2026-12-01",
    "periodEnd": "2026-12-31",
    "spent": "3400000.00",
    "remaining": "600000.00",
    "usagePercent": "85.00",
    "level": "NEAR_LIMIT"
  },
  "createdAt": "2026-11-01T09:00:00+07:00",
  "updatedAt": "2026-11-01T09:00:00+07:00",
  "version": 0
}
```

- `category = null` là ngân sách tổng.
- `level`: `NORMAL` (< ngưỡng cảnh báo), `NEAR_LIMIT` (≥ ngưỡng cảnh báo và < ngưỡng vượt), `EXCEEDED` (≥ ngưỡng vượt). Ngưỡng lấy từ `user_preferences`.
- `usagePercent`: chuỗi 2 chữ số thập phân, làm tròn `HALF_UP`; `remaining` có thể âm.
- Kỳ đầu và kỳ cuối bị cắt theo `startDate` và `endDate`: ngân sách tháng bắt đầu ngày 10 thì tháng đầu chỉ tính khoản chi từ ngày 10.
- `level` so bằng số tiền, không bằng `usagePercent` đã làm tròn.
- `currentPeriod`: kỳ chứa ngày tham chiếu; `null` nếu ngày đó nằm ngoài `[startDate, endDate]`. `isActive` = ngày tham chiếu nằm trong khoảng hiệu lực.

### 8.1. `GET /budgets`

Tham số: `date` (ngày tham chiếu, mặc định hôm nay). Response `200`: mảng `BudgetResponse`, ngân sách tổng trước rồi theo tên, tính mức dùng bằng truy vấn gộp (không N+1).

### 8.2. `POST /budgets`

Request `CreateBudgetRequest`:

| Trường | Quy tắc |
|---|---|
| `name` | bắt buộc, 1–100 |
| `categoryId` | tuỳ chọn; nếu có phải là danh mục `EXPENSE` `ACTIVE` của người dùng; khi sửa được giữ danh mục cũ dù đã lưu trữ |
| `amount` | tiền > 0 |
| `period` | `BudgetPeriod` |
| `startDate` | bắt buộc |
| `endDate` | bắt buộc với `CUSTOM`; ≥ `startDate` |

Response `201` `BudgetResponse`. Lỗi: `400`, `404`, `409 BUDGET_DUPLICATE`, `422 CATEGORY_TYPE_MISMATCH`, `422 CATEGORY_ARCHIVED`.

### 8.3. `GET /budgets/{id}`

Tham số: `periods` (số kỳ trước cần xem, mặc định 6, từ 1 tới 24). Response `200` `BudgetResponse` có thêm:

```json
"history": [
  { "periodStart": "2026-11-01", "periodEnd": "2026-11-30", "spent": "3900000.00", "remaining": "100000.00", "usagePercent": "97.50", "level": "NEAR_LIMIT" }
]
```

Các kỳ trước tính bằng số tiền ngân sách hiện tại (A12, hạn chế đã biết). Không trả kỳ trước `startDate`. `history` gồm các kỳ đã kết thúc, mới nhất trước; ngân sách đã hết hạn (kể cả `CUSTOM`) thì kỳ cuối nằm ở đây.

### 8.4. `PUT /budgets/{id}`

Request: các trường như §8.2 và `version`. Response `200`. Lỗi: như §8.2, thêm `409 CONCURRENT_MODIFICATION`.

### 8.5. `DELETE /budgets/{id}`

Xoá cứng. Response `204`.

---

## 9. Mục tiêu tiết kiệm: `/savings-goals`

`SavingsGoalResponse`:

```json
{
  "id": 3,
  "name": "Du lịch Đà Lạt",
  "description": null,
  "targetAmount": "10000000.00",
  "currentAmount": "4000000.00",
  "remainingAmount": "6000000.00",
  "progressPercent": "40.00",
  "wallet": { "id": 12, "name": "Quỹ du lịch", "status": "ACTIVE" },
  "startDate": "2026-10-01",
  "targetDate": "2027-04-30",
  "status": "IN_PROGRESS",
  "completedAt": null,
  "createdAt": "2026-10-01T09:00:00+07:00",
  "updatedAt": "2026-12-20T08:00:00+07:00",
  "version": 2
}
```

- `currentAmount` = `wallets.current_balance` của ví tiết kiệm. `remainingAmount` tối thiểu `"0.00"`. `progressPercent` có thể vượt 100, làm tròn xuống 2 chữ số để không hiện `100.00` khi còn thiếu tiền.

### 9.1. `GET /savings-goals`

Tham số: `status` (lặp được). Response `200`: mảng, theo thứ tự tạo.

### 9.2. `POST /savings-goals`

Request `CreateSavingsGoalRequest`:

| Trường | Quy tắc |
|---|---|
| `name` | bắt buộc, 1–100 |
| `description` | tối đa 500 |
| `targetAmount` | tiền > 0 |
| `startDate` | bắt buộc |
| `targetDate` | tuỳ chọn, ≥ `startDate` |
| `walletId` | tuỳ chọn: ví `SAVINGS` `ACTIVE` có sẵn, chưa gắn mục tiêu |
| `newWalletName` | dùng khi không có `walletId`; mặc định = `name` |

Không có `walletId` thì tạo ví `SAVINGS` mới số dư 0. Nếu số dư ví có sẵn đã ≥ mục tiêu thì tạo ở trạng thái `COMPLETED`.

Response `201`. Lỗi: `400`, `404`, `409 SAVINGS_WALLET_ALREADY_LINKED`, `422 WALLET_NOT_SAVINGS`, `422 WALLET_ARCHIVED`.

### 9.3. `GET /savings-goals/{id}`

Response `200` `SavingsGoalResponse`.

### 9.4. `PUT /savings-goals/{id}`

Request: `name`, `description`, `targetAmount`, `startDate`, `targetDate`, `status` (tuỳ chọn, bỏ trống là giữ nguyên; chỉ nhận `IN_PROGRESS` để mở lại hoặc `CANCELLED` để huỷ), `version`.

Chỉ khi `targetAmount` thực sự thay đổi: `IN_PROGRESS` và số dư ≥ mục tiêu mới → `COMPLETED` (thông báo nếu chưa từng gửi); `COMPLETED` và số dư < mục tiêu mới → `IN_PROGRESS`. Sửa các trường khác không đổi trạng thái.

Response `200`. Lỗi: `400`, `404`, `409 CONCURRENT_MODIFICATION`.

### 9.5. `DELETE /savings-goals/{id}`

Xoá mục tiêu và lịch sử góp/rút; ví tiết kiệm và các giao dịch `TRANSFER` giữ nguyên (§10.6). Response `204`.

### 9.6. `POST /savings-goals/{id}/complete`

Đánh dấu hoàn thành thủ công, kể cả khi chưa đạt mục tiêu. Mục tiêu `CANCELLED` → `422 GOAL_CANCELLED`. Response `200`.

Quy tắc trạng thái tự động (thực hiện trong hook sổ cái):

- Số dư đi từ < mục tiêu lên ≥ mục tiêu khi `IN_PROGRESS` → `COMPLETED`, thông báo `GOAL_COMPLETED` (dedup `goal-completed:{goalId}`, chỉ một lần).
- Số dư giảm khi `COMPLETED` (rút, chi, sửa hoặc xoá lần góp) **không** đổi trạng thái (A30). Người dùng mở lại bằng `PUT` với `status = IN_PROGRESS`.

---

## 10. Góp và rút tiết kiệm

`ContributionResponse`:

```json
{
  "id": 21,
  "direction": "DEPOSIT",
  "amount": "2000000.00",
  "contributionDate": "2026-12-20",
  "transactionId": 381,
  "counterpartWallet": { "id": 7, "name": "Vietcombank" },
  "note": null,
  "createdAt": "2026-12-20T08:00:00+07:00"
}
```

### 10.1. `GET /savings-goals/{id}/contributions`

Phân trang, sắp xếp theo `contributionDate` (mặc định `desc`). Không trả bản ghi đã xoá mềm. Gồm cả góp và rút.

### 10.2. `POST /savings-goals/{id}/contributions`

Request `CreateContributionRequest`:

| Trường | Quy tắc |
|---|---|
| `clientRequestId` | bắt buộc, UUID |
| `sourceWalletId` | bắt buộc, ví `ACTIVE`, khác ví của mục tiêu |
| `amount` | tiền > 0 |
| `contributionDate` | bắt buộc, không ở tương lai |
| `note` | tối đa 1000 |

Xử lý: tạo `TRANSFER` (nguồn → ví tiết kiệm, tiêu đề "Góp tiết kiệm: {tên mục tiêu}") qua chính `TransactionService`, nên `goal_contributions` được tạo bởi cùng hook như giao dịch tạo từ màn Giao dịch.

Response `201` (hoặc `200` khi gửi lặp):

```json
{ "contribution": { "...": "ContributionResponse" }, "transaction": { "...": "TransactionResponse" }, "goal": { "...": "SavingsGoalResponse" } }
```

- Gửi lặp trả kết quả cũ kể cả khi mục tiêu đã bị huỷ sau đó. `contribution` là `null` nếu giao dịch cũ không còn là lần góp, rút của mục tiêu này (ví dụ đã sửa sang ví khác).
- Tiêu đề giao dịch tối đa 100 ký tự; tên mục tiêu dài thì được cắt bớt, kết thúc bằng "…".

Lỗi: `400`, `404`, `422 GOAL_CANCELLED`, `422 WALLET_ARCHIVED`, `422 TRANSACTION_DATE_IN_FUTURE`, `422 CONTRIBUTION_WALLET_INVALID`, `422 SAVINGS_BALANCE_NEGATIVE` (khi ví nguồn cũng là ví `SAVINGS`).

### 10.3. `POST /savings-goals/{id}/withdrawals`

Request như §10.2 nhưng `destinationWalletId` thay cho `sourceWalletId`. Tạo `TRANSFER` ví tiết kiệm → ví đích, tiêu đề "Rút tiết kiệm: {tên mục tiêu}". Rút quá số dư → `422 SAVINGS_BALANCE_NEGATIVE`.

Mục tiêu `COMPLETED` vẫn góp/rút được; `CANCELLED` bị chặn ở hai endpoint này (`TRANSFER` tạo từ màn Giao dịch vẫn được ghi nhận góp/rút theo §10.6).

---

## 11. Giao dịch định kỳ: `/recurring-transactions`

`RecurringTransactionResponse`:

```json
{
  "id": 9,
  "name": "Tiền thuê nhà",
  "type": "EXPENSE",
  "amount": "5000000.00",
  "wallet": { "id": 7, "name": "Vietcombank", "status": "ACTIVE" },
  "toWallet": null,
  "category": { "id": 19, "name": "Nhà ở", "icon": "house", "color": "#14B8A6", "status": "ACTIVE" },
  "note": null,
  "frequency": "MONTHLY",
  "mode": "AUTO",
  "startDate": "2026-01-01",
  "endDate": null,
  "nextRunDate": "2027-01-01",
  "status": "ACTIVE",
  "pendingCount": 0,
  "createdAt": "2025-12-28T09:00:00+07:00",
  "updatedAt": "2026-12-01T00:05:00+07:00",
  "version": 12
}
```

### 11.1. `GET /recurring-transactions`

Tham số: `status` (lặp được). Response `200`: mảng, sắp theo `nextRunDate`.

### 11.2. `POST /recurring-transactions`

Request `CreateRecurringTransactionRequest`:

| Trường | Quy tắc |
|---|---|
| `name` | bắt buộc, 1–100 |
| `type` | `INCOME`, `EXPENSE`, `TRANSFER` |
| `amount` | tiền > 0 |
| `walletId`, `toWalletId`, `categoryId` | như giao dịch; ví/danh mục phải `ACTIVE` |
| `note` | tối đa 1000 |
| `frequency` | `RecurringFrequency` |
| `mode` | `AUTO` / `CONFIRM` |
| `startDate` | bắt buộc, ≥ hôm nay |
| `endDate` | tuỳ chọn, ≥ `startDate` |

`nextRunDate = startDate`. Response `201`. Lỗi: như §7.2 (trừ ngày tương lai) và `422 RECURRING_START_IN_PAST`.

### 11.3. `GET /recurring-transactions/{id}`

Response `200`.

### 11.4. `PUT /recurring-transactions/{id}`

Request: các trường như §11.2 và `version`. Không ảnh hưởng giao dịch đã tạo. Kỳ đang `PENDING_CONFIRMATION` giữ nguyên. `nextRunDate` tính lại = kỳ đầu tiên (theo lịch mới tính từ `startDate`) ≥ max(hôm nay, ngày dự kiến của kỳ đã ghi log gần nhất + 1). Riêng quy tắc `ACTIVE` không đổi `startDate` và `frequency` thì giữ nguyên `nextRunDate`, để kỳ đã đến hạn mà bộ lập lịch chưa kịp xử lý không bị mất. Quy tắc `ENDED` mà đặt `endDate` mới về sau → `ACTIVE` lại.

`startDate` được giữ nguyên nếu không đổi; nếu đổi thì phải ≥ hôm nay.

Response `200`. Lỗi: như §11.2, thêm `409 CONCURRENT_MODIFICATION`.

### 11.5. `DELETE /recurring-transactions/{id}`

Xoá cứng quy tắc và lịch sử thực hiện; giao dịch đã tạo giữ nguyên (`recurring_transaction_id` → `NULL`). Response `204`.

### 11.6. `POST /recurring-transactions/{id}/pause` và `/resume`

- `pause`: chỉ từ `ACTIVE` → `PAUSED`. Kỳ đang chờ xác nhận vẫn giữ và vẫn hết hạn như bình thường.
- `resume`: chỉ từ `PAUSED` → `ACTIVE`; `nextRunDate` = kỳ đầu tiên ≥ max(hôm nay, kỳ đã ghi log gần nhất + 1); không xử lý bù thời gian tạm dừng (§11.5). Nếu kỳ đó sau `endDate` → `ENDED`.
- Sai trạng thái → `409 RECURRING_NOT_ACTIVE`. Response `200`.

### 11.7. `POST /recurring-transactions/{id}/skip-next`

Bổ sung so với PRD §25: bỏ qua kỳ sắp tới (chưa có bản ghi lịch sử nên không dùng được endpoint skip theo `executionId`). Ghi log `SKIPPED` cho `nextRunDate`, chuyển `nextRunDate` sang kỳ kế tiếp. Chỉ khi `ACTIVE`. Response `200` `RecurringTransactionResponse`.

### 11.8. `GET /recurring-transactions/{id}/executions`

Phân trang, sắp theo `scheduledDate desc`. `RecurringExecutionResponse`:

```json
{
  "id": 140,
  "scheduledDate": "2026-12-01",
  "status": "COMPLETED",
  "amount": "5000000.00",
  "transactionId": 377,
  "failureReason": null,
  "expiresOn": null,
  "processedAt": "2026-12-01T00:05:12+07:00"
}
```

- `transactionId` là `null` khi kỳ chưa có giao dịch, hoặc giao dịch đã bị xoá (hoàn tác thì có lại).
- `pendingCount` của quy tắc chỉ đếm kỳ còn xác nhận được, tức hôm nay chưa tới `expiresOn`.

### 11.9. `POST /recurring-transactions/{id}/executions/{executionId}/skip`

Chỉ với kỳ `PENDING_CONFIRMATION` chưa tới `expiresOn` → `SKIPPED`. Sai trạng thái hoặc đã hết hạn → `409 EXECUTION_NOT_PENDING`. Response `200` `RecurringExecutionResponse`.

### 11.10. `POST /recurring-transactions/{id}/executions/{executionId}/confirm`

Request `ConfirmExecutionRequest`: `amount` (tuỳ chọn, tiền > 0; mặc định số tiền của kỳ).

Xử lý trong một transaction: khoá quy tắc, rồi khoá bản ghi kỳ (thứ tự khoá ở `ARCHITECTURE.md` §6.3), kiểm tra vẫn `PENDING_CONFIRMATION` và chưa tới `expiresOn`, tạo giao dịch với `transactionDate = scheduledDate` qua `TransactionService` (áp dụng mọi quy tắc: ví/danh mục `ACTIVE`, ví `SAVINGS` không âm), chuyển `COMPLETED`.

Response `200`:

```json
{ "execution": { "...": "RecurringExecutionResponse" }, "transaction": { "...": "TransactionResponse" } }
```

Lỗi: `409 EXECUTION_NOT_PENDING` (kể cả đã hết hạn), `422 WALLET_ARCHIVED`, `422 CATEGORY_ARCHIVED`, `422 SAVINGS_BALANCE_NEGATIVE`. Khi xác nhận thất bại vì lỗi nghiệp vụ, kỳ vẫn ở `PENDING_CONFIRMATION` để người dùng xử lý.

---

## 12. Báo cáo: `/reports`

Tham số chung:

| Tham số | Ý nghĩa |
|---|---|
| `from`, `to` | bắt buộc (trừ `overview`); tối đa 5 năm (`422 REPORT_RANGE_TOO_LARGE`) |
| `walletId` | lặp được |
| `categoryId` | lặp được |
| `type` | lặp được; với các tổng thu/chi chỉ `INCOME`/`EXPENSE` có tác dụng, giá trị khác bị bỏ qua (chỉ gửi `TRANSFER` thì như không lọc) |

Mọi số liệu do `ReportCalculationService` tính, dùng chung cho Dashboard, báo cáo và xuất file. Thu chỉ tính `INCOME`, chi chỉ tính `EXPENSE`; `TRANSFER`/`ADJUSTMENT` không bao giờ vào tổng thu/chi; không tính giao dịch đã xoá.

### 12.1. `GET /reports/overview`

Dữ liệu cho Dashboard. Tham số: `range` (`TODAY`, `THIS_WEEK`, `THIS_MONTH` mặc định, `LAST_MONTH`, `CUSTOM`), `from`/`to` (bắt buộc khi `CUSTOM`). Backend quy đổi `range` theo `Asia/Ho_Chi_Minh`, tuần bắt đầu thứ Hai.

```json
{
  "from": "2026-12-01",
  "to": "2026-12-31",
  "totalBalance": "25350000.00",
  "totalIncome": "18000000.00",
  "totalExpense": "9650000.00",
  "netCashFlow": "8350000.00",
  "incomeExpenseSeries": [ { "bucket": "2026-12-01", "income": "0.00", "expense": "120000.00" } ],
  "bucketUnit": "DAY",
  "expenseByCategory": [ { "categoryId": 15, "name": "Ăn uống", "color": "#F97316", "icon": "utensils", "total": "3400000.00", "percent": "35.23" } ],
  "monthlyExpenseTrend": [ { "month": "2026-07", "expense": "8900000.00" } ],
  "budgets": [ { "budgetId": 5, "name": "Ăn uống tháng", "amount": "4000000.00", "spent": "3400000.00", "usagePercent": "85.00", "level": "NEAR_LIMIT" } ],
  "negativeWallets": [ { "id": 4, "name": "Tiền mặt", "currentBalance": "-200000.00" } ]
}
```

- `bucketUnit`: `DAY` nếu khoảng ≤ 62 ngày, ngược lại `MONTH`.
- `incomeExpenseSeries` có đủ mọi mốc trong khoảng, mốc không có giao dịch thì bằng `"0.00"`. Mốc tháng luôn là ngày 1, nhưng chỉ cộng giao dịch nằm trong khoảng lọc.
- `percent`: chuỗi 2 chữ số thập phân, làm tròn `HALF_UP`, nên tổng có thể lệch 100 một chút.
- `totalBalance` là số dư hiện tại, không phụ thuộc khoảng lọc. `negativeWallets` chỉ gồm ví đang hoạt động.
- `monthlyExpenseTrend`: 6 tháng gần nhất tính tới tháng của `to`.
- `budgets`: kỳ hiện tại của các ngân sách đang hiệu lực, dùng nhiều nhất trước, không phụ thuộc khoảng lọc.
- Giao dịch gần đây lấy riêng qua `GET /transactions?size=5`.

### 12.2. `GET /reports/income-expense`

Thêm tham số `groupBy` (`DAY`, `WEEK`, `MONTH`; bỏ trống thì chọn theo độ dài khoảng như `bucketUnit` ở §12.1). Mốc tuần là ngày thứ Hai, có thể nằm trước `from`, nhưng chỉ cộng giao dịch nằm trong khoảng lọc. Dùng cho báo cáo thu nhập, chi tiêu, báo cáo tháng (`groupBy=DAY`, khoảng một tháng) và báo cáo năm (`groupBy=MONTH`, khoảng một năm).

```json
{
  "from": "2026-01-01", "to": "2026-12-31", "groupBy": "MONTH",
  "totalIncome": "216000000.00", "totalExpense": "118000000.00", "netCashFlow": "98000000.00",
  "series": [ { "bucket": "2026-01-01", "income": "18000000.00", "expense": "9100000.00", "net": "8900000.00" } ]
}
```

### 12.3. `GET /reports/category`

Thêm tham số `categoryType` (`INCOME`/`EXPENSE`, bắt buộc); không dùng `type`.

```json
{ "from": "...", "to": "...", "categoryType": "EXPENSE", "total": "9650000.00",
  "items": [ { "categoryId": 15, "name": "Ăn uống", "color": "#F97316", "icon": "utensils", "status": "ACTIVE", "total": "3400000.00", "percent": "35.23", "transactionCount": 42 } ] }
```

Danh mục đã lưu trữ vẫn xuất hiện (§7.5).

### 12.4. `GET /reports/cash-flow`

Dòng tiền theo kỳ: thu, chi, ròng và luỹ kế ròng. Tham số `groupBy` như §12.2.

```json
{ "from": "...", "to": "...", "groupBy": "MONTH",
  "series": [ { "bucket": "2026-01-01", "income": "18000000.00", "expense": "9100000.00", "net": "8900000.00", "cumulativeNet": "8900000.00" } ] }
```

### 12.5. `GET /reports/wallet`

Tham số `walletId` bắt buộc (một ví). Gồm mọi loại giao dịch như biến động số dư (§12.4 PRD), lấy từ `ledger_entries`. `from`, `to` bắt buộc. `balanceSeries` có đủ mọi ngày trong khoảng, `balance` là số dư cuối ngày; ngày không có giao dịch thì bằng ngày trước.

`entries` phân trang bằng `page` và `size` (mặc định 50, tối đa 100), xếp từ cũ tới mới; trong cùng một ngày xếp theo id giao dịch. `balanceAfter` là số dư ngay sau bút toán đó. `totalOut` là số dương.

```json
{
  "wallet": { "id": 7, "name": "Vietcombank", "type": "BANK" },
  "from": "2026-12-01", "to": "2026-12-31",
  "openingBalance": "10000000.00",
  "closingBalance": "12350000.00",
  "totalIn": "20000000.00",
  "totalOut": "17650000.00",
  "byType": { "INCOME": "18000000.00", "EXPENSE": "-9650000.00", "TRANSFER": "-8000000.00", "ADJUSTMENT": "2000000.00" },
  "balanceSeries": [ { "date": "2026-12-01", "balance": "10120000.00" } ],
  "entries": { "items": [ { "transactionId": 377, "date": "2026-12-01", "type": "EXPENSE", "displayTitle": "Tiền thuê nhà", "amount": "-5000000.00", "balanceAfter": "5000000.00" } ], "page": 0, "size": 50, "totalElements": 61, "totalPages": 2 }
}
```

Trong `byType` và `entries`, `amount` là số có dấu theo bút toán của ví này.

### 12.6. `GET /reports/export`

Tham số: `format` (`XLSX` / `PDF`), `report` (`INCOME_EXPENSE`, `CATEGORY`, `CASH_FLOW`, `WALLET`, `TRANSACTIONS`) và đúng các tham số lọc của báo cáo tương ứng. `TRANSACTIONS` xuất danh sách giao dịch theo bộ lọc của `GET /transactions` (không phân trang, `from`/`to` không bắt buộc). `WALLET` nhận đúng một `walletId`; `TRANSACTIONS` nhận tối đa một. Tham số không thuộc báo cáo đang xuất thì bỏ qua.

`TRANSACTIONS` và `WALLET` tối đa 10.000 dòng; nhiều hơn thì trả `422 REPORT_RANGE_TOO_LARGE`, không cắt bớt.

Response `200`:

- `Content-Type`: `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` hoặc `application/pdf`.
- `Content-Disposition: attachment; filename="finora-<report>-<from>-<to>.<ext>"`, ví dụ `finora-income-expense-2026-12-01-2026-12-31.xlsx`; không lọc ngày nào thì bỏ phần đó.

Excel: Apache POI, cột tiền kiểu số định dạng `#,##0`; số hơn 15 chữ số ghi bằng chữ vì Excel không giữ đủ. Ngày theo định dạng trong Cài đặt. Đầu file ghi bộ lọc đã áp dụng. PDF: Thymeleaf + openhtmltopdf, nhúng font Be Vietnam Pro (A20); tiền và ngày theo định dạng trong Cài đặt, khổ dọc, riêng `TRANSACTIONS` khổ ngang; ký tự font không có (biểu tượng cảm xúc, chữ Hán) hiện thành `?`. Lỗi: `400`, `409 EXPORT_IN_PROGRESS` (mỗi người chỉ xuất một file tại một thời điểm), `422 REPORT_RANGE_TOO_LARGE`, `429 RATE_LIMITED` (§1.8).

---

## 13. Thông báo: `/notifications`

`NotificationResponse`:

```json
{ "id": 88, "type": "BUDGET_NEAR_LIMIT", "title": "Ngân sách sắp hết", "body": "Ngân sách \"Ăn uống tháng\" đã dùng 85%.", "link": "/budgets/5", "isRead": false, "createdAt": "2026-12-20T08:00:05+07:00" }
```

### 13.1. `GET /notifications`

Tham số: `isRead` (tuỳ chọn), `page`, `size`; mới nhất trước, không nhận `sort`. `link` là đường dẫn trong app, có thể `null`.

### 13.2. `GET /notifications/unread-count`

Response `200` `{ "count": 3 }`. Frontend hỏi định kỳ 60 giây khi tab đang mở (A18).

### 13.3. `PATCH /notifications/{id}/read`

Đánh dấu đã đọc, idempotent. Response `200` `NotificationResponse`. Lỗi: `404`.

### 13.4. `PATCH /notifications/read-all`

Response `200` `{ "updated": 3 }`.

---

## 14. Cài đặt: `/settings`

`SettingsResponse`:

```json
{
  "theme": "SYSTEM",
  "dateFormat": "DD_MM_YYYY",
  "numberFormat": "DOT_GROUPING",
  "defaultWalletId": 7,
  "notifications": { "BUDGET": true, "GOAL": true, "RECURRING": true, "ACCOUNT": true },
  "budgetWarningThreshold": "80.00",
  "budgetExceededThreshold": "100.00",
  "currency": "VND",
  "language": "vi",
  "timeZone": "Asia/Ho_Chi_Minh"
}
```

`ACCOUNT` luôn `true`. `currency`, `language`, `timeZone` và hai ngưỡng ngân sách chỉ đọc trong MVP.

### 14.1. `GET /settings`

Response `200` `SettingsResponse`.

### 14.2. `PUT /settings`

Request `UpdateSettingsRequest`: `theme`, `dateFormat`, `numberFormat`, `defaultWalletId` (ví `ACTIVE` hoặc `null`), `notifications` (đối tượng gồm `BUDGET`, `GOAL`, `RECURRING`; khoá `ACCOUNT` nếu gửi bị bỏ qua). Các trường chỉ đọc nếu gửi lên bị bỏ qua.

Response `200` `SettingsResponse`. Lỗi: `400`, `404` (ví), `422 WALLET_ARCHIVED`.

---

## 15. OpenAPI

springdoc-openapi sinh tài liệu từ code tại `/api/v1/docs` (JSON) và `/api/v1/swagger-ui` (chỉ bật ở profile `local`). Tài liệu này là hợp đồng; code phải khớp, khác biệt nào cũng phải sửa tài liệu trong cùng thay đổi.

---

## 16. Điểm đã duyệt (22/12/2026)

1. Endpoint bổ sung `GET /auth/csrf` và `POST /recurring-transactions/{id}/skip-next`.
2. Ví, danh mục, ngân sách, mục tiêu, quy tắc định kỳ trả mảng đầy đủ, không phân trang.
3. Ngày giao dịch không được ở tương lai; ngày bắt đầu quy tắc định kỳ không được ở quá khứ.
4. Giới hạn rate limit ở §1.8.
5. Đăng ký xong tự đăng nhập; đặt lại mật khẩu xong không tự đăng nhập.
6. Đổi `targetAmount` có thể chuyển mục tiêu giữa `IN_PROGRESS` và `COMPLETED`; số dư giảm thì không (A30).
7. Báo cáo tối đa 5 năm; xuất danh sách giao dịch tối đa 10.000 dòng.
8. `avatarUrl` là URL presigned hết hạn sau 1 giờ.
