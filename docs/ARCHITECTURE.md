# Finora: Kiến trúc hệ thống

> Nguồn: `docs/PRD.md` (Phần V và Phụ lục A), `CLAUDE.md`, `.claude/rules/`.
> Tên bảng, cột, enum theo `docs/DATABASE.md`; endpoint và mã lỗi theo `docs/API_SPECIFICATION.md`.
> Các giả định trong tài liệu này đã được product owner duyệt ngày 22/12/2026 (PRD Phụ lục A, A30–A39).

---

## 1. Tổng quan và nguyên tắc

- Client – server. Next.js chỉ làm frontend; mọi nghiệp vụ, tính toán tài chính, phân quyền, lập lịch nằm ở Spring Boot (A1, PRD §20).
- Monorepo: `frontend/`, `backend/`, `docs/`.
- Trình duyệt chỉ nói chuyện với domain của frontend. Next.js rewrite `/api/*` sang backend nên cookie session là cookie cùng domain (A16).
- Một nguồn sự thật cho số dư: bảng `ledger_entries`; `wallets.current_balance` là cache cập nhật trong cùng transaction (A3).
- Một service tính toán dùng chung cho Dashboard, báo cáo và xuất file (PRD §12.4).
- Làm đúng trước, tối ưu sau: ràng buộc ở database cho các bất biến quan trọng (cô lập dữ liệu, hình dạng giao dịch, ví tiết kiệm không âm, chống trùng).

---

## 2. Sơ đồ tổng thể

```mermaid
flowchart LR
    U[Trình duyệt] -->|HTTPS: trang, /api/v1/*| N
    subgraph Vercel
        N[Next.js App Router<br/>SSR + rewrite /api]
    end
    N -->|HTTPS rewrite /api/v1/*<br/>Cookie, X-XSRF-TOKEN, X-Finora-*| B
    subgraph VPS
        RP[Caddy<br/>TLS] --> B[Spring Boot API<br/>Java 21]
        B --> S[Bộ lập lịch<br/>@Scheduled]
    end
    N -.-> RP
    B -->|JDBC| DB[(PostgreSQL 17<br/>dữ liệu + spring_session)]
    B -->|SMTP| M[Dịch vụ email<br/>Resend/Brevo]
    B -->|S3 API| R2[Cloudflare R2<br/>ảnh đại diện]
    U -->|GET URL presigned| R2
```

Ghi chú:

- Rewrite đi qua reverse proxy trên VPS (đường nét đứt là cùng một luồng): `Next.js → https://api.<domain> → Spring Boot :8080`.
- Ảnh đại diện tải trực tiếp từ R2 bằng URL presigned, không đi qua backend.
- Local: `docker compose` chạy PostgreSQL; backend, frontend và PostgreSQL dùng cổng đọc từ `.env` ở gốc repo (mặc định `8080`, `3000`, `5432`), rewrite tới `http://localhost:${BACKEND_PORT}`. Nhiều git worktree chạy cùng lúc được nhờ mỗi worktree có `.env` riêng (§13.1).

---

## 3. Cấu trúc thư mục frontend

```
frontend/
├── next.config.ts                 # rewrites /api/:path* → ${BACKEND_URL}/api/:path*
├── scripts/next.mjs              # đọc ../.env rồi chạy `next dev|build|start` đúng cổng (xem §13.1)
├── components.json                # shadcn/ui
├── vitest.config.mts
├── playwright.config.ts
├── tests/e2e/                     # Playwright
└── src/
    ├── proxy.ts                   # chặn route (app) khi không có cookie → /login; gắn IP client cho /api (§5.1)
    ├── app/
    │   ├── layout.tsx             # font, ThemeProvider, QueryClientProvider, Toaster
    │   ├── globals.css            # CSS variables sáng/tối (UI_GUIDELINES §2)
    │   ├── (marketing)/page.tsx   # trang giới thiệu
    │   ├── (auth)/
    │   │   ├── login/page.tsx
    │   │   ├── register/page.tsx
    │   │   ├── forgot-password/page.tsx
    │   │   └── reset-password/page.tsx
    │   └── (app)/
    │       ├── layout.tsx         # AppShell: sidebar, topbar, bottom nav; gọi /auth/me
    │       ├── dashboard/page.tsx
    │       ├── transactions/page.tsx
    │       ├── transactions/new/page.tsx
    │       ├── transactions/[id]/edit/page.tsx
    │       ├── wallets/page.tsx
    │       ├── wallets/[id]/page.tsx
    │       ├── categories/page.tsx
    │       ├── budgets/page.tsx
    │       ├── budgets/[id]/page.tsx
    │       ├── goals/page.tsx
    │       ├── goals/[id]/page.tsx
    │       ├── recurring/page.tsx
    │       ├── recurring/[id]/page.tsx
    │       ├── reports/page.tsx
    │       ├── notifications/page.tsx
    │       ├── profile/page.tsx
    │       └── settings/page.tsx
    ├── components/
    │   ├── ui/                    # shadcn đã chỉnh theo design system
    │   ├── layout/                # app-shell, sidebar, bottom-nav, topbar, page-header
    │   ├── common/                # money, date-label, empty-state, error-state, confirm-dialog...
    │   ├── charts/                # wrapper Recharts theo design system
    │   └── <feature>/             # transactions/, wallets/, budgets/, goals/, recurring/...
    ├── features/<feature>/
    │   ├── api.ts                 # gọi endpoint qua api-client
    │   ├── queries.ts             # hook TanStack Query + query keys
    │   ├── schemas.ts             # Zod: form + parse response
    │   └── types.ts
    ├── lib/
    │   ├── api-client.ts          # fetch /api/v1, gửi X-XSRF-TOKEN, parse ProblemDetail → ApiError
    │   ├── money.ts               # định dạng tiền theo preference, parse input → chuỗi
    │   ├── date.ts                # định dạng ngày, "Hôm nay/Hôm qua", ngày hôm nay theo VN
    │   ├── query-client.ts
    │   └── utils.ts               # cn()
    └── messages/vi.ts             # chuỗi giao diện tiếng Việt, ánh xạ mã lỗi → thông điệp
```

Nguyên tắc:

- Server Component cho khung trang; dữ liệu người dùng lấy ở client bằng TanStack Query (cookie session đi kèm request trình duyệt). Không gọi backend từ Server Component trong MVP, để chỉ có một đường đi cho cookie và CSRF.
- Query key theo module: `['transactions', filters]`, `['wallets']`... Sau khi tạo/sửa/xoá giao dịch, invalidate `transactions`, `wallets`, `reports`, `budgets`, `savings-goals`.
- Tiền giữ dạng chuỗi trong state; chỉ chuyển sang số để vẽ biểu đồ (`Number(...)`, an toàn với VND tới 2^53).
- `proxy.ts` (tên cũ là `middleware.ts`, đổi từ Next.js 16) phải nằm trong `src/`, cùng cấp `app/`; đặt ở gốc `frontend/` thì Next.js bỏ qua.
- `proxy.ts` chỉ kiểm tra sự có mặt của cookie để chuyển hướng sớm; quyết định thật là `401` từ backend, `api-client` gặp `401` thì chuyển về `/login?next=...`. Danh sách route cần đăng nhập ở `lib/private-paths.ts`. Người còn cookie vẫn mở được `/login`, vì cookie có thể đã hết hạn và chuyển đi sẽ gây lặp vô hạn. `next` chỉ được dẫn tới trang trong cùng origin (`lib/navigation.ts`).

---

## 4. Cấu trúc thư mục backend

```
backend/
├── build.gradle.kts               # phiên bản cố định
├── settings.gradle.kts
└── src/
    ├── main/
    │   ├── java/vn/finora/
    │   │   ├── FinoraApplication.java
    │   │   ├── common/
    │   │   │   ├── error/         # ApiException, ErrorCode, GlobalExceptionHandler (@RestControllerAdvice)
    │   │   │   ├── money/         # MoneyJson (mọi BigDecimal trong JSON là chuỗi)
    │   │   │   ├── time/          # AppClock (Clock zone Asia/Ho_Chi_Minh), DateRange (tuần/tháng/năm)
    │   │   │   ├── security/      # CurrentUser, @AuthenticatedUserId resolver
    │   │   │   ├── web/           # PageResponse, SortWhitelist, TraceIdFilter
    │   │   │   └── event/         # các domain event dùng chung
    │   │   ├── config/            # SecurityConfig, SessionConfig, JacksonConfig, SchedulingConfig,
    │   │   │                      # R2Config, MailConfig, RateLimitConfig, OpenApiConfig
    │   │   ├── auth/              # đăng ký, đăng nhập, đổi/quên/đặt lại mật khẩu, rate limit
    │   │   ├── user/              # hồ sơ, ảnh đại diện
    │   │   ├── settings/          # user_preferences
    │   │   ├── wallet/
    │   │   ├── category/          # gồm DefaultCategories
    │   │   ├── ledger/            # LedgerService, LedgerEntry, ReconciliationJob
    │   │   ├── transaction/       # TransactionService, TransactionLifecycleHook, PurgeDeletedTransactionsJob
    │   │   ├── budget/            # BudgetService, BudgetAlertListener
    │   │   ├── savings/           # SavingsGoalService, GoalContributionHook
    │   │   ├── recurring/         # RecurringService, RecurringScheduler, RecurringOccurrenceProcessor, RecurrenceCalculator
    │   │   ├── report/            # ReportCalculationService, ReportDocuments, XlsxWriter, PdfWriter
    │   │   ├── notification/      # NotificationService, các listener AFTER_COMMIT
    │   │   └── infra/             # mail (MailSender), storage (AvatarStorage cho R2)
    │   │       # mỗi module nghiệp vụ: controller/ service/ repository/ entity/ dto/
    │   └── resources/
    │       ├── application.yml
    │       ├── application-local.yml
    │       ├── application-prod.yml
    │       ├── db/migration/      # V1__spring_session.sql ... (DATABASE.md §7)
    │       ├── templates/report/  # Thymeleaf cho PDF
    │       ├── templates/mail/    # email đặt lại mật khẩu
    │       └── fonts/             # Be Vietnam Pro TTF
    └── test/java/vn/finora/
        ├── support/               # IntegrationTest base (Testcontainers), MutableClock, fixtures
        └── <module>/              # unit test + integration test theo module
```

Package gốc `vn.finora`.

### 4.1. Phụ thuộc giữa các module

```mermaid
flowchart TD
    auth --> user
    auth --> settings
    auth --> category
    auth --> infra
    user --> infra
    settings --> user
    settings --> wallet
    wallet --> ledger
    wallet --> user
    transaction --> ledger
    transaction --> wallet
    transaction --> category
    savings --> transaction
    savings --> wallet
    savings --> ledger
    budget --> report
    budget --> category
    budget --> settings
    recurring --> transaction
    report --> transaction
    report --> wallet
    notification -.lắng nghe event.-> budget
    notification -.lắng nghe event.-> savings
    notification -.lắng nghe event.-> recurring
    notification -.lắng nghe event.-> auth
    notification -.lắng nghe event.-> user
    notification -.lắng nghe event.-> transaction
    notification --> settings
```

Quy tắc:

- Module chỉ gọi **service** của module khác, không gọi repository của module khác.
- `transaction` không phụ thuộc `savings`. `transaction` khai báo interface `TransactionLifecycleHook`; `savings` cài đặt `GoalContributionHook`. Hook chạy **đồng bộ, trong cùng transaction** (không dùng event bất đồng bộ cho phần cần nhất quán).
- Tương tự, `wallet` và `category` không phụ thuộc module dùng chúng: `wallet` khai báo `WalletTransactions` (số dư đầu kỳ, ví đã có giao dịch chưa), `category` khai báo `CategoryUsage` (danh mục có đang được dùng không); `transaction` cài đặt cả hai. `wallet` còn khai báo `WalletRecurring` (ví có đang được quy tắc định kỳ dùng không; `recurring` cài đặt, cùng với `CategoryUsage`), `WalletGoals` (ví gắn mục tiêu nào) và `transaction` khai báo `TransactionGoalLinks` (giao dịch là lần góp, rút của mục tiêu nào); `savings` cài đặt cả hai. `budget` cũng cài đặt `CategoryUsage`; giao dịch định kỳ sẽ cài đặt thêm sau. `report` khai báo `OverviewBudgets` cho phần ngân sách của Dashboard và `budget` cài đặt, để `report` không phụ thuộc ngược vào `budget`.
- `notification` không được module nghiệp vụ gọi trực tiếp; nó lắng nghe event sau commit (§9).

### 4.2. Tầng trong mỗi module

Controller (HTTP, `@Valid`) → Service (nghiệp vụ, `@Transactional`) → Repository → Entity. Controller không gọi repository. DTO là `record`; mapping viết tay.

Người dùng hiện tại lấy bằng tham số `@AuthenticatedUserId Long userId` (resolver đọc từ `SecurityContext`). Mọi phương thức repository nhận `userId`: `findByIdAndUserId`, `existsByUserIdAnd...`; không dùng `findById` trần cho tài nguyên của người dùng.

---

## 5. Xác thực: session, CSRF, rewrite

### 5.1. Rewrite cùng domain

`next.config.ts`:

```ts
async rewrites() {
  return [{ source: '/api/:path*', destination: `${process.env.BACKEND_URL}/api/:path*` }];
}
```

- Backend đặt cookie **không có thuộc tính `Domain`**, nên trình duyệt gắn cookie với domain frontend. Vercel chuyển tiếp `Set-Cookie` nguyên vẹn.
- CORS: không cần vì trình duyệt chỉ thấy một origin. Backend **không** bật CORS (không có `Access-Control-Allow-Origin`), đó là cấu hình chặt nhất (PRD §16).
- Backend vẫn truy cập được trực tiếp qua `api.<domain>`, nên không được tin bất kỳ header IP nào nếu thiếu khoá bí mật dưới đây.
- IP thật cho rate limit (A37): Vercel thường không có dải IP ra cố định nên không thể tin theo IP proxy. `proxy.ts` chạy cho cả `/api/*`, **ghi đè** hai header trên request chuyển tiếp: `X-Finora-Client-IP` (IP client do Vercel cung cấp) và `X-Finora-Proxy-Secret` (`PROXY_SHARED_SECRET`). Backend so sánh khoá bằng phép so sánh thời gian hằng; đúng thì dùng `X-Finora-Client-IP`, sai hoặc thiếu thì bỏ qua header và dùng IP kết nối mà reverse proxy trên VPS nhìn thấy. Không log khoá này. Đây là rủi ro chính cần kiểm chứng ở spike giai đoạn 1 (A28), gồm cả việc header do `proxy.ts` đặt có đi qua rewrite tới backend không.
- **Đã kiểm chứng trên Vercel ngày 22/12/2026 (G1-9)**, backend profile `prod` sau Cloudflare Tunnel: cookie giữ đủ `Secure`/`HttpOnly`/`SameSite=Lax` và gắn với domain frontend; thiếu hoặc sai CSRF trả `403`; backend nhận đúng IP người dùng; tự gửi `X-Finora-Client-IP`, `X-Real-IP`, `X-Forwarded-For`, `X-Vercel-Forwarded-For`, `Forwarded` đều không đổi được IP; đăng xuất xong dùng lại cookie cũ bị `401`. Chưa kiểm chứng: reverse proxy trên VPS (giai đoạn 8).

### 5.2. Session

- Spring Session JDBC, bảng `spring_session` tạo bằng Flyway.
- Cookie `FINORA_SESSION`: `HttpOnly`, `SameSite=Lax`, `Secure` ở production (`finora.cookies.secure`), `Path=/`, `Max-Age` 400 ngày nên còn sau khi đóng trình duyệt. Cookie chỉ được gửi lúc đăng nhập nên hạn của nó không dùng để tính 7 ngày; server giữ hạn thật. Khai báo bằng bean `CookieSerializer` trong `SessionConfig`.
- Hết hạn sau 7 ngày kể từ lần dùng cuối (`spring.session.timeout`), không có ô chọn "ghi nhớ đăng nhập".
- Đăng nhập (`SessionLogin`, dùng chung cho đăng nhập và đăng ký): `SessionAuthenticationStrategy` đổi session id và cấp CSRF token mới. Principal name = `userId` dạng chuỗi để `FindByIndexNameSessionRepository` tìm session theo người dùng.
- Đổi mật khẩu: xoá mọi session của người dùng trừ session hiện tại. Đặt lại mật khẩu: xoá tất cả.
- Đăng xuất: invalidate session, xoá cookie.

### 5.3. CSRF

- `CookieCsrfTokenRepository.withHttpOnlyFalse()` (cookie `XSRF-TOKEN`), handler `CsrfTokenRequestAttributeHandler` (không dùng BREACH masking vì token đọc từ cookie).
- Handler đặt `csrfRequestAttributeName = null` để token được đọc ở mọi request, nhờ đó cookie luôn được đặt mà không cần filter riêng; `GET /auth/csrf` bảo đảm có cookie trước request ghi đầu tiên.
- `api-client.ts` đọc cookie và gửi `X-XSRF-TOKEN` cho mọi method ghi. Nhận `403 CSRF_INVALID` thì gọi `/auth/csrf` rồi thử lại **một lần**.

### 5.4. Luồng

```mermaid
sequenceDiagram
    participant Br as Trình duyệt
    participant Nx as Next.js (rewrite)
    participant Be as Spring Boot
    participant Db as PostgreSQL
    Br->>Nx: GET /api/v1/auth/csrf
    Nx->>Be: GET /api/v1/auth/csrf
    Be-->>Br: 204 Set-Cookie XSRF-TOKEN
    Br->>Nx: POST /api/v1/auth/login (X-XSRF-TOKEN)
    Nx->>Be: chuyển tiếp + IP client + khoá proxy
    Be->>Be: rate limit, kiểm tra CSRF, BCrypt
    Be->>Db: tạo spring_session
    Be-->>Br: 200 Set-Cookie FINORA_SESSION (HttpOnly, Lax)
    Br->>Nx: GET /api/v1/transactions (Cookie)
    Nx->>Be: chuyển tiếp
    Be->>Db: đọc session → userId
    Be-->>Br: 200 dữ liệu của userId
```

### 5.5. Rate limit

Bucket4j in-memory (một instance backend), khoá theo IP, theo email đã chuẩn hoá hoặc theo người dùng, giới hạn ở `API_SPECIFICATION.md` §1.8. `RateLimiter` được gọi trong controller, sau khi dữ liệu hợp lệ và trước BCrypt, vì khoá theo email cần đọc body. Đăng nhập đúng cũng tính một lượt; form sai định dạng thì không. Lượt hồi dần đều theo thời gian (ví dụ 5 lần/phút là cứ 12 giây hồi một lượt). IPv6 tính chung theo dải /64. Khởi động lại backend thì đếm lại từ đầu. Nếu sau này chạy nhiều instance thì chuyển sang lưu ở PostgreSQL.

### 5.6. Mật khẩu và token

- BCrypt cost 12.
- Token đặt lại mật khẩu: 32 byte từ `SecureRandom`, Base64URL; DB chỉ lưu SHA-256. So sánh bằng tra cứu hash (không cần so sánh hằng thời gian).
- Mật khẩu dài tối đa 72 **byte** UTF-8 (giới hạn của BCrypt; chữ có dấu chiếm 2–3 byte), kiểm tra bằng validator riêng để trả `400` thay vì lỗi `500`.
- Quên mật khẩu: request chỉ kiểm tra rate limit rồi giao toàn bộ phần tìm email, tạo token và gửi SMTP cho một executor nền (`@Async`, hàng đợi có giới hạn), trả `202` ngay. Nhờ vậy thời gian phản hồi không cho biết email có tồn tại hay không. Lỗi gửi chỉ ghi log. Hàng đợi đầy thì bỏ yêu cầu và ghi log.
- Tạo token và đặt lại mật khẩu đều khoá dòng người dùng trước, nên mỗi lúc chỉ có một liên kết còn hiệu lực và mỗi liên kết chỉ dùng được một lần, kể cả khi hai request chạy cùng lúc. Đổi mật khẩu và huỷ phiên (`UserSessions`) nằm trong cùng transaction.
- Email không ghi họ tên người dùng, vì ai cũng đăng ký được bằng email người khác và có thể đặt tên là lời lừa đảo.

### 5.7. Header bảo mật

- Trang web: `next.config.ts` đặt `Content-Security-Policy`, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: same-origin` (riêng trang đặt lại mật khẩu là `no-referrer` vì địa chỉ có token), `Permissions-Policy`, `Cross-Origin-Opener-Policy`. Response của `/api` dùng header mặc định của Spring Security, kèm `Cache-Control: no-store`.
- CSP chỉ cho tải và gửi dữ liệu trong domain của Finora, cấm nhúng vào trang khác. Thêm dịch vụ ngoài (ví dụ ảnh đại diện trên R2) thì phải thêm domain vào `img-src` hoặc `connect-src`, nếu không trình duyệt chặn.
- CSP vẫn cho script viết thẳng trong HTML (`'unsafe-inline'`), vì Next.js và next-themes cần. Chặn được bằng nonce, nhưng khi đó mọi trang phải dựng lại ở mỗi lần mở, không còn trang tĩnh. Chống chèn mã dựa vào việc React và Thymeleaf luôn hiện dữ liệu người dùng như chữ: không dùng `dangerouslySetInnerHTML` hay `th:utext`.
- HSTS của trang web do Vercel đặt, của `api.<domain>` do Caddy đặt (`deploy/caddy/Caddyfile`).
- Test Playwright dùng `support.ts` tự hỏng nếu trang nào bị CSP chặn thứ gì.

---

## 6. Thiết kế sổ cái

### 6.1. Thành phần

- `LedgerService` (module `ledger`): **nơi duy nhất** ghi `ledger_entries` và `wallets.current_balance`.
- `TransactionService` (module `transaction`): kiểm tra nghiệp vụ, ghi `transactions`, gọi `LedgerService`, gọi các `TransactionLifecycleHook`.
- Mọi đường tạo/sửa/xoá giao dịch (màn Giao dịch, điều chỉnh ví, số dư đầu kỳ, góp/rút, định kỳ, xác nhận kỳ) đều đi qua `TransactionService`.

Hàm sinh bút toán (thuần, dễ unit test):

| Loại | Bút toán |
|---|---|
| `INCOME` | `(wallet_id, +amount)` |
| `EXPENSE` | `(wallet_id, −amount)` |
| `TRANSFER` | `(wallet_id, −amount)`, `(to_wallet_id, +amount)` |
| `ADJUSTMENT` | `(wallet_id, amount)` (amount có dấu) |

### 6.2. Luồng trong một transaction

```
@Transactional (READ COMMITTED)
1. Kiểm tra quy tắc chỉ cần nội dung giao dịch (trường theo loại, TRANSFER khác ví, ngày không ở tương lai), và version khi sửa
2. walletIds = các ví bị ảnh hưởng (bút toán cũ ∪ bút toán mới)
3. LedgerService.lockWallets(userId, walletIds)   -- SELECT ... ORDER BY id FOR UPDATE
   Sau khi khoá: tìm lại clientRequestId (tạo) hoặc đọc lại version từ database (sửa, xoá, hoàn tác);
   kiểm tra ví thuộc người dùng và ACTIVE khi cần; đọc danh mục với FOR SHARE và kiểm tra loại, trạng thái
4. Ghi transactions (insert/update/đặt deleted_at)
5. LedgerService.replaceEntries(...): bút toán cũ đọc từ sổ cái, bút toán mới do giao dịch sinh ra
     kiểm tra ví SAVINGS không âm sau thay đổi  -- ném SAVINGS_BALANCE_NEGATIVE
     xoá bút toán cũ, cộng ngược vào current_balance
     tạo bút toán mới, cộng vào current_balance
6. Gọi TransactionLifecycleHook (đồng bộ goal_contributions, cập nhật trạng thái mục tiêu)
7. Publish domain event (ExpenseRecordedEvent, GoalCompletedEvent...) → xử lý AFTER_COMMIT
```

Số dư được cập nhật bằng `UPDATE wallets SET current_balance = current_balance + :delta WHERE id = :id` sau khi đã khoá, không đọc-sửa-ghi qua entity, để tránh ghi đè. Ví `SAVINGS` được kiểm tra **trước** câu `UPDATE`, trên số dư đã khoá cộng chênh lệch, để trả lỗi nghiệp vụ rõ ràng; ràng buộc `ck_wallets_savings_non_negative` là lớp chặn cuối.

Entity `Wallet` map `current_balance` với `@Column(updatable = false)`. Nếu không, Hibernate mặc định ghi lại mọi cột khi lưu, nên một request đổi tên ví đọc số dư trước đó có thể ghi đè số dư vừa thay đổi (câu cộng delta không tăng `version` nên khoá lạc quan không phát hiện). `LedgerService` cộng delta bằng SQL nên entity `Wallet` đã nạp trước đó còn giữ số dư cũ; service ví phải nạp lại (`refresh`) trước khi trả số dư mới.

Đọc lại `version` sau khi khoá là bắt buộc, `@Version` một mình không đủ: nếu lần sửa đến sau gửi đúng dữ liệu cũ thì Hibernate không ghi gì, không phát hiện xung đột, và sổ cái bị ghi theo dữ liệu cũ.

| Thao tác | Bút toán cũ | Bút toán mới | Thêm |
|---|---|---|---|
| Tạo | không có | theo loại | kiểm tra `clientRequestId` trước bước 3 |
| Sửa | của giao dịch hiện tại | theo dữ liệu mới | so `version` |
| Xoá mềm | của giao dịch hiện tại | không có | đặt `deleted_at` cho giao dịch và `goal_contributions` |
| Hoàn tác | không có | theo dữ liệu giao dịch | xoá `deleted_at`; không kiểm tra ví/danh mục `ACTIVE` (A26) |

### 6.3. Thứ tự khoá và deadlock

- Luôn khoá ví theo `id` tăng dần trong **một** câu `SELECT ... FOR UPDATE`. Hai giao dịch chạm cùng tập ví sẽ xếp hàng, không deadlock.
- Không khoá thêm ví nào sau bước 3. Hook tiết kiệm chỉ đọc ví đã khoá và ghi `savings_goals`/`goal_contributions`.
- Thứ tự chung: quy tắc định kỳ → bản ghi kỳ → ví. Bộ lập lịch và `confirm` đều khoá quy tắc trước khi gọi `TransactionService` (khoá ví). `confirm` bắt buộc làm vậy vì chèn giao dịch có `recurring_transaction_id` sẽ khiến PostgreSQL tự khoá dòng quy tắc để kiểm tra khoá ngoại; nếu lúc đó đã giữ ví thì có thể deadlock với bộ lập lịch.

### 6.4. Chống gửi lặp

1. Trước khi khoá: tìm `(user_id, client_request_id)`, kể cả bản ghi đã xoá mềm (truy vấn native). Có thì trả bản ghi đó.
2. Nếu hai request trùng đến đồng thời, một request bị `uq_transactions_client_request` chặn khi insert. Bắt `DataIntegrityViolationException` cho đúng constraint này, rollback, đọc lại bằng transaction mới và trả bản ghi đã có (`200`, `Idempotent-Replay: true`).
3. Điều chỉnh số dư: tìm lại `client_request_id` **sau khi khoá ví**, trước khi tính chênh lệch. Nếu không, request trùng phải chờ khoá sẽ thấy chênh lệch bằng 0 và trả nhầm `ADJUSTMENT_NO_DIFFERENCE`.

### 6.5. Hook tiết kiệm

`GoalContributionHook.afterChange(userId, oldTx, newTx)`:

- Tìm các mục tiêu có `wallet_id` thuộc {ví nguồn, ví đích} của giao dịch mới khi giao dịch là `TRANSFER`.
- Với mỗi mục tiêu: ví tiết kiệm là ví đích → `DEPOSIT`; là ví nguồn → `WITHDRAWAL`.
- So với các bản ghi `goal_contributions` hiện có của giao dịch: cập nhật `amount`/`contribution_date`, tạo mới, hoặc xoá cứng bản ghi không còn đúng (giao dịch đổi ví hoặc đổi loại). Xoá mềm/hoàn tác giao dịch thì đặt/xoá `deleted_at` tương ứng.
- Với mỗi ví tiết kiệm bị ảnh hưởng (kể cả do `EXPENSE`/`INCOME`/`ADJUSTMENT`), nếu mục tiêu `IN_PROGRESS` và số dư vừa đi từ dưới lên tới mức mục tiêu thì chuyển `COMPLETED` và publish `GoalCompletedEvent`. Mục tiêu người dùng mở lại lúc đã đủ tiền thì không tự hoàn thành lại khi góp thêm. Không bao giờ tự chuyển `COMPLETED` về `IN_PROGRESS` khi số dư giảm (A30, `API_SPECIFICATION.md` §9.6).
- `SavingsGoalService` cũng khoá ví tiết kiệm trước khi đọc và đổi mục tiêu, nên trạng thái không bao giờ được quyết định theo số dư cũ. Góp và rút gọi `TransactionCreator` ngoài transaction, vì xử lý gửi lặp cần mở transaction mới.

### 6.6. Ranh giới transaction

- Một request ghi = một transaction ở tầng service (`@Transactional` trên phương thức public của service).
- Việc sau commit (thông báo, gửi email) chạy ngoài transaction chính; lỗi ở đó không làm hỏng nghiệp vụ đã lưu.
- Bộ lập lịch: mỗi **kỳ** một transaction riêng (§7.3).
- Isolation mặc định `READ COMMITTED`; tính nhất quán số dư dựa vào khoá hàng, không dựa vào `SERIALIZABLE`.

### 6.7. Đối soát

- `ReconciliationJob` chạy hằng ngày lúc 03:30 (giờ VN), chạy truy vấn `DATABASE.md` §6.7; có lệch thì ghi log mức `ERROR` kèm `walletId` (không tự sửa).
- Integration test gọi cùng truy vấn sau mỗi kịch bản sổ cái.

---

## 7. Bộ lập lịch giao dịch định kỳ

### 7.1. Chu kỳ chạy

- `@Scheduled(cron = "0 5 * * * *", zone = "Asia/Ho_Chi_Minh")`: phút thứ 5 mỗi giờ (PRD §11.5).
- `today = LocalDate.now(clock)` với `Clock` zone `Asia/Ho_Chi_Minh` được inject; test thay bằng `MutableClock`.
- Thứ tự mỗi lần chạy: (1) hết hạn kỳ chờ, (2) xử lý kỳ đến hạn, (3) thông báo kỳ sắp tới.

### 7.2. Tính lịch

`RecurrenceCalculator` (hàm thuần):

- `occurrence(rule, k) = start_date + k × chu kỳ` với `plusDays(k)`, `plusWeeks(k)`, `plusMonths(k)`, `plusYears(k)`. Luôn tính từ `start_date`, nên ngày 31 → 28/29/30 ở tháng ngắn rồi trở lại 31; 29/02 → 28/02 ở năm không nhuận (PRD §11.5).
- `nextOnOrAfter(rule, date)`: kỳ nhỏ nhất ≥ `date`.
- Kỳ vượt `end_date` thì quy tắc chuyển `ENDED`, `next_run_date = NULL`.

### 7.3. Xử lý kỳ đến hạn (chống trùng, bù kỳ lỡ)

```
skipped = {}                         -- quy tắc lỗi bất ngờ trong lượt chạy này
lặp:
  T1 = transaction mới:
    SELECT quy tắc ACTIVE có next_run_date <= today, id không thuộc skipped
      ORDER BY next_run_date, id LIMIT 1 FOR UPDATE SKIP LOCKED
    không còn → dừng
    d = next_run_date
    đã có log của (rule, d) → chỉ đẩy next_run_date, commit
    AUTO:
      TransactionService.createFromRecurring(rule, d)  -- transactionDate = d
      thành công → COMPLETED, transaction_id
    CONFIRM:
      kiểm tra ví, danh mục còn ACTIVE (lỗi thì FAILED như AUTO, không hỏi một kỳ không ghi được)
      expires_on = min(occurrence kế tiếp nếu còn trong end_date, d + 7 ngày)
      expires_on <= today → EXPIRED ngay (kỳ bù đã quá hạn), event RecurringExpired
      ngược lại → PENDING_CONFIRMATION, event RecurringPendingConfirmation
    next_run_date = occurrence kế tiếp; vượt end_date → ENDED

  T1 ném lỗi nghiệp vụ (ví/danh mục ARCHIVED, ví SAVINGS âm):
    rollback toàn bộ T1, rồi T2 = transaction mới:
      khoá lại quy tắc; không còn ACTIVE hoặc next_run_date <> d → bỏ qua
      ghi log FAILED + failure_reason (nếu chưa có log), đẩy next_run_date, event RecurringFailed
  T1 hoặc T2 ném lỗi bất ngờ:
    rollback, log ERROR, thêm quy tắc vào skipped; lượt chạy giờ sau thử lại
```

- Mỗi kỳ là một transaction: lỗi ở một kỳ chỉ rollback kỳ đó. Danh sách `skipped` bảo đảm một quy tắc lỗi không bị chọn lại liên tục và không chặn các quy tắc khác.
- `RecurringScheduler` chạy theo `finora.recurring.cron` (phút thứ 5 mỗi giờ, giờ Việt Nam). Test tắt lịch này và tự gọi `run()`.
- `FOR UPDATE SKIP LOCKED` + kiểm tra log khi đang giữ khoá quy tắc + unique `(recurring_transaction_id, scheduled_date)`: chạy lại hoặc chạy song song không tạo trùng (A29).
- Bù kỳ lỡ: vòng lặp tự xử lý mọi kỳ `<= today`, đúng một lần mỗi kỳ, theo thứ tự ngày.
- Không dùng `PROPAGATION_NESTED`: `JpaTransactionManager` mặc định không hỗ trợ, và savepoint không hoàn tác trạng thái persistence context. Cũng không tạo giao dịch bằng `REQUIRES_NEW` bên trong T1, vì khoá ngoại tới quy tắc sẽ chờ chính khoá mà T1 đang giữ.
- Tạm dừng: quy tắc `PAUSED` không được chọn. Tiếp tục: `next_run_date = nextOnOrAfter(max(today, kỳ đã ghi log gần nhất + 1))`, không bù và không lặp lại kỳ đã xử lý hay đã bỏ qua.

### 7.4. Hết hạn kỳ chờ

```sql
UPDATE recurring_execution_logs e
SET status = 'EXPIRED', processed_at = :now
FROM recurring_transactions r
WHERE r.id = e.recurring_transaction_id AND e.status = 'PENDING_CONFIRMATION' AND e.expires_on <= :today
RETURNING e.id, e.user_id, r.id, r.name, e.amount, e.scheduled_date;
```

Mỗi dòng trả về sinh event `RecurringExpired`. Xác nhận (`confirm`) khoá quy tắc, rồi khoá dòng log (thứ tự ở §6.3) và kiểm tra lại `expires_on > today`, nên không có tranh chấp giữa xác nhận và hết hạn.

### 7.5. Thông báo kỳ sắp tới

Quy tắc `ACTIVE` có `next_run_date = today + 1` → thông báo `RECURRING_UPCOMING`, `dedup_key = recurring-upcoming:{ruleId}:{date}`. Chạy mỗi giờ nhưng dedup bảo đảm một lần.

### 7.6. Job nền khác

| Job | Lịch (giờ VN) | Việc |
|---|---|---|
| `PurgeDeletedTransactionsJob` | 03:00 hằng ngày | Xoá cứng `transactions` có `deleted_at < now() − 30 ngày` (theo lô 500); `goal_contributions` xoá theo `CASCADE` |
| `PasswordResetTokenCleanupJob` | 03:15 hằng ngày | Xoá token hết hạn quá 7 ngày |
| `ReconciliationJob` | 03:30 hằng ngày | §6.7 |
| Dọn session | Spring Session mặc định | Xoá session hết hạn |

Một instance backend nên không cần khoá phân tán. Các job đều idempotent nếu chạy lặp.

---

## 8. Ngân sách

- Không lưu mức đã chi; tính trực tiếp từ `transactions` (A12).
- `Budget.periodAt(date)`: tuần thứ Hai–Chủ nhật, tháng, năm dương lịch; `CUSTOM` = `[start_date, end_date]`. Kỳ đầu bị cắt ở `start_date`, kỳ cuối bị cắt ở `end_date`.
- `BudgetViews` dùng `ReportCalculationService.expenses(...)` để cùng một cách tính với báo cáo; mọi ngân sách và mọi kỳ lấy trong một truy vấn.

---

## 9. Thông báo

### 9.1. Sự kiện sau commit

Module nghiệp vụ publish event qua `ApplicationEventPublisher` trong transaction. `notification` xử lý bằng:

```java
@AfterCommitListener   // = @Async(notificationExecutor) + @TransactionalEventListener(AFTER_COMMIT) + @Transactional(REQUIRES_NEW)
public void on(ExpenseRecordedEvent event) { ... }
```

- Chạy ở luồng nền `notificationExecutor`, không chạy trên thread của request: sau khi commit, request vẫn giữ kết nối database, nên xin thêm kết nối cho `REQUIRES_NEW` có thể làm cạn connection pool và treo ứng dụng khi đông request. Thông báo vì vậy có thể xuất hiện chậm hơn response một chút.
- `notificationExecutor` có một luồng, nên thông báo được ghi theo đúng thứ tự sự việc. Test gửi một việc rỗng vào đó rồi chờ để biết mọi thông báo đã ghi xong.
- Exception chỉ được ghi log, không ảnh hưởng response.
- Nếu transaction rollback, event bị bỏ (PRD §13: chỉ thông báo khi nghiệp vụ đã lưu).

| Event | Phát từ | Thông báo |
|---|---|---|
| `ExpenseRecordedEvent(userId, before, after)` | `TransactionRecorder`, khi giao dịch sau thay đổi là `EXPENSE` | Listener tính lại ngân sách ở **kỳ hiện tại**; khoản chi làm mức dùng tăng và mức dùng đang ở ngưỡng → `BUDGET_NEAR_LIMIT`/`BUDGET_EXCEEDED`. Nhảy qua cả hai ngưỡng thì chỉ báo ngưỡng cao |
| `GoalCompletedEvent` | hook tiết kiệm; `SavingsGoalService` khi đổi số tiền mục tiêu. Người dùng tự đánh dấu hoàn thành thì không phát | `GOAL_COMPLETED` |
| `RecurringEvent.Upcoming`, `.PendingConfirmation`, `.Expired`, `.Failed` | bộ lập lịch | `RECURRING_*` |
| `PasswordChangedEvent`, `PasswordResetEvent` | `user`, `auth` | `ACCOUNT_*` |

### 9.2. Chống trùng và tuỳ chọn

- Ghi bằng `INSERT ... ON CONFLICT (user_id, dedup_key) WHERE dedup_key IS NOT NULL DO NOTHING` với `dedup_key` theo `DATABASE.md` §4.13. Ngưỡng ngân sách: mỗi ngưỡng một lần mỗi kỳ (A18), kể cả khi chi tiêu giảm rồi tăng lại.
- Trước khi ghi, kiểm tra `user_preferences.notification_settings` theo nhóm; nhóm `ACCOUNT` luôn bật.
- Tiền và ngày trong nội dung viết theo tuỳ chọn định dạng của người dùng lúc tạo thông báo; đổi tuỳ chọn sau đó không viết lại thông báo cũ.
- Giao dịch hồi tố rơi vào kỳ đã qua không sinh thông báo ngân sách.

### 9.3. Phía frontend

Chuông trên topbar gọi `GET /notifications/unread-count` mỗi 60 giây khi tab hiển thị (`refetchInterval` + `refetchIntervalInBackground: false`). Danh sách ở trang Thông báo hỏi lại cùng nhịp. Tab và số trang nằm trên URL (`?tab=unread&page=1`).

---

## 10. Báo cáo và xuất file

- `ReportCalculationService` cung cấp các hàm tổng hợp (`sumByType`, `sumByCategory`, `seriesByBucket`, `walletMovements`) bằng truy vấn tổng hợp ở database (`DATABASE.md` §6). Dashboard (`/reports/overview`), các báo cáo, ngân sách và xuất file đều gọi các hàm này.
- `ReportDocuments` dựng nội dung file từ chính các service mà API báo cáo dùng, trả về `ReportDocument` không phụ thuộc loại file; mỗi loại file chỉ là một cách ghi `ReportDocument`.
- Xuất Excel: `XlsxWriter`, Apache POI `SXSSFWorkbook` (ghi theo luồng), cột tiền kiểu số. Excel chỉ có số `double`, nên đây là nơi duy nhất đổi `BigDecimal` sang `double`, chỉ để ghi file.
- Báo cáo cần nhiều truy vấn (báo cáo ví, xuất file) chạy ở `REPEATABLE_READ` để mọi số cùng một thời điểm.
- Xuất PDF: `PdfWriter`, render Thymeleaf (`templates/report/report.html`) → HTML → openhtmltopdf, font Be Vietnam Pro nhúng từ `resources/fonts` (giấy phép OFL đi kèm). 10.000 dòng mất khoảng 11 giây trên máy phát triển và chạy được với heap 512 MB, nên mỗi lúc chỉ tạo một file PDF, yêu cầu sau xếp hàng. Mỗi người dùng xuất tối đa 10 file/phút (§5.5) và chỉ một file tại một thời điểm (`409 EXPORT_IN_PROGRESS`), nên một người không chiếm hết hàng chờ.
- Giới hạn khoảng thời gian và số dòng (`API_SPECIFICATION.md` §12.6) để không vượt thời gian chờ của rewrite trên Vercel. Đo thời gian thực tế qua Vercel ở G8-4, khi đã có VPS.

---

## 11. Xử lý lỗi tập trung

- `ApiException(ErrorCode code, String detail, List<FieldProblem> errors)`; `ErrorCode` là enum chứa HTTP status, `title` tiếng Việt.
- `GlobalExceptionHandler` (`@RestControllerAdvice`, kế thừa `ResponseEntityExceptionHandler`) trả `ProblemDetail` với `code`, `errors`, `traceId`:

| Exception | Kết quả |
|---|---|
| `ApiException` | theo `ErrorCode` |
| `MethodArgumentNotValidException`, `ConstraintViolationException`, `HttpMessageNotReadableException` | `400 VALIDATION_FAILED` kèm `errors` |
| `ObjectOptimisticLockingFailureException` | `409 CONCURRENT_MODIFICATION` |
| `DataIntegrityViolationException` | ánh xạ theo tên constraint (ví dụ `ck_wallets_savings_non_negative` → `SAVINGS_BALANCE_NEGATIVE`, `uq_budgets_*` → `BUDGET_DUPLICATE`); không khớp → `500` |
| `AuthenticationException` | `401 UNAUTHENTICATED` (entry point trả JSON, không redirect) |
| `CsrfException`/`AccessDeniedException` | `403 CSRF_INVALID` |
| `MaxUploadSizeExceededException` | `413 AVATAR_TOO_LARGE` |
| còn lại | `500 INTERNAL_ERROR`, log `ERROR` kèm stack trace |

- Lỗi xảy ra ngoài Spring MVC (trong filter, trong Tomcat) đi qua `FallbackErrorController` (`/error`) để có cùng định dạng.
- Lỗi `401/403` của Spring Security cũng đi qua cùng định dạng (cấu hình `AuthenticationEntryPoint` và `AccessDeniedHandler`).

---

## 12. Logging

- SLF4J + Logback. Profile `prod` dùng structured logging có sẵn của Spring Boot (`logging.structured.format.console=ecs`); `local` dùng dạng chữ.
- `TraceIdFilter` sinh `traceId` cho mỗi request, đặt vào MDC cùng `userId` (khi đã đăng nhập) và trả trong `ProblemDetail`.
- Mức log: `INFO` cho sự kiện nghiệp vụ (tạo/xoá giao dịch kèm id, không kèm ghi chú), `WARN` cho lỗi nghiệp vụ lặp lại bất thường và rate limit, `ERROR` cho lỗi hệ thống và lệch đối soát.
- Không bao giờ log: mật khẩu, khoá proxy, token đặt lại, giá trị cookie, CSRF token, nội dung ghi chú. Email được che (`a***@example.com`).
- Bộ lập lịch log mỗi lần chạy: số kỳ xử lý, số `FAILED`, số `EXPIRED`, thời gian chạy.

---

## 13. Cấu hình môi trường và secrets

| Profile | Dùng cho |
|---|---|
| `local` | máy phát triển, PostgreSQL qua docker compose, Swagger UI bật, email vào Mailpit (docker compose) |
| `test` | Testcontainers, `MutableClock`, email giả |
| `prod` | VPS; cookie `Secure`; Swagger tắt |

Biến môi trường (secrets chỉ đến từ đây, không hard-code, không commit `.env`; mọi biến có mặt trong `.env.example` với giá trị giả):

| Biến | Phía | Ý nghĩa |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | backend | `local`/`prod` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | backend | PostgreSQL |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `MAIL_FROM` | backend (`prod`) | email đặt lại mật khẩu, cổng 587 với STARTTLS bắt buộc; local luôn dùng Mailpit |
| `MAILPIT_SMTP_PORT`, `MAILPIT_UI_PORT` | docker compose, backend, Playwright | cổng nhận mail và trang xem mail của Mailpit, mặc định `1025` và `8025` |
| `R2_ENDPOINT`, `R2_ACCESS_KEY_ID`, `R2_SECRET_ACCESS_KEY`, `R2_BUCKET` | backend | ảnh đại diện |
| `APP_BASE_URL` | backend | domain frontend, dùng trong liên kết email |
| `PROXY_SHARED_SECRET` | backend, frontend (server) | khoá ngẫu nhiên ≥ 32 byte để backend tin `X-Finora-Client-IP` (§5.1); hai phía cùng giá trị, không đặt tiền tố `NEXT_PUBLIC_` |
| `BACKEND_URL` | frontend (server) | đích rewrite, ví dụ `https://api.<domain>`; local mặc định `http://localhost:${BACKEND_PORT}` |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | docker compose | PostgreSQL local |
| `COMPOSE_PROFILES`, `BACKUP_DIR` | docker compose | `backup` để bật sao lưu dữ liệu local hằng ngày; thư mục chứa bản sao lưu, mặc định `~/finora-backups` |
| `COMPOSE_PROJECT_NAME` | docker compose | tên project, mặc định `finora`; tách container, network, volume giữa các worktree |
| `POSTGRES_PORT` | docker compose, backend | cổng PostgreSQL trên máy, mặc định `5432` |
| `BACKEND_PORT` | backend, frontend | cổng Spring Boot, mặc định `8080` |
| `FRONTEND_PORT` | frontend, Playwright | cổng Next.js dev, mặc định `3000` |

Production: biến của backend nằm trong `deploy/.env` trên VPS, quyền `600` (mẫu: `deploy/.env.example`); biến frontend khai báo trong Vercel. Các bước cài và vận hành: `DEPLOYMENT.md`. Những điểm chính của `deploy/`:

- `compose.yml`: chỉ Caddy mở cổng ra Internet. Backend chạy bằng tài khoản thường, ổ đĩa chỉ đọc; database dùng tài khoản `finora` không có quyền quản trị.
- Caddy bỏ `X-Finora-Proxy-Secret` khỏi log lỗi, đặt HSTS cho `api.<domain>`, và giữ request chờ trong lúc backend khởi động lại.
- `release.sh` sao lưu trước khi đổi phiên bản và quay về bản cũ nếu bản mới không chạy được. Flyway không quay lui, nên migration phải để bản backend liền trước vẫn chạy được: thêm cột trước, xoá cột ở lần deploy sau.
- `vercel.json` đặt vùng chạy `sin1` (Singapore). Vùng mặc định ở Mỹ làm mỗi lần gọi `/api` phải đi vòng qua Mỹ.

### 13.1. Cổng và project Docker Compose theo `.env` (chạy nhiều worktree)

Mục tiêu: hai hoặc nhiều git worktree (`.claude/worktrees/<tên>`, xem `docs/prompts/agent-teams.md`) chạy cùng lúc mà không tranh cổng và không dùng chung database. Mỗi worktree có một `.env` riêng ở gốc; mọi cổng và tên project chỉ đọc từ file này, **không hard-code ở đâu khác**.

Cách mỗi phía đọc `.env` (không thêm dependency):

| Phía | Cách đọc |
|---|---|
| Docker Compose | Tự đọc `.env` cạnh `docker-compose.yml`. `COMPOSE_PROJECT_NAME` là biến chuẩn của Compose. Cổng khai báo `ports: ["127.0.0.1:${POSTGRES_PORT:-5432}:5432"]` (chỉ máy này kết nối được). **Không** đặt `container_name` và không đặt tên volume/network cố định, để Compose tự gắn tiền tố theo tên project |
| Backend | `application.yml`: `spring.config.import: optional:file:../.env[.properties]` (chạy `./gradlew bootRun` trong `backend/`); `spring.profiles.active: ${SPRING_PROFILES_ACTIVE:prod}` để nhận profile từ `.env`, thiếu biến thì chạy `prod`; `server.port: ${BACKEND_PORT:8080}`; profile `local` dựng URL DB `${DB_URL:jdbc:postgresql://localhost:${POSTGRES_PORT:5432}/${POSTGRES_DB:finora}}`. Biến môi trường thật vẫn ưu tiên hơn file |
| Frontend | `pnpm dev`, `build`, `start` chạy qua `node scripts/next.mjs`: đọc `../.env` bằng `process.loadEnvFile` của Node, đặt `BACKEND_URL` mặc định `http://localhost:${BACKEND_PORT}` nếu chưa có, rồi chạy Next.js với cổng `FRONTEND_PORT`. Không có `.env` (Vercel) thì `BACKEND_URL` bắt buộc phải khai báo, thiếu thì build báo lỗi |
| Playwright | `playwright.config.ts` đọc `../.env` cùng cách, `baseURL` và `webServer.port` theo `FRONTEND_PORT` |
| Testcontainers | Không cần cấu hình: mỗi lần chạy test dùng container và cổng ngẫu nhiên riêng |

Chỉ đặt giá trị gốc trong `.env` (không viết `DB_URL=...${POSTGRES_PORT}...`), vì Node không nội suy biến trong `.env`; giá trị dẫn xuất được tính ở code như bảng trên.

**Cookie khi nhiều worktree cùng chạy trên `localhost`.** Cookie không phân biệt cổng, nên `localhost:3000` và `localhost:3010` dùng chung `FINORA_SESSION` và `XSRF-TOKEN`: đăng nhập ở worktree này sẽ ghi đè phiên ở worktree kia. Cách xử lý: mỗi worktree mở bằng tên miền con riêng của `localhost`, ví dụ `http://budget.localhost:3010` (trình duyệt tự trỏ `*.localhost` về máy mình; cookie không có `Domain` nên chỉ gắn với đúng tên đó). Đặt `APP_BASE_URL` theo tên này. Next.js dev cho phép sẵn `*.localhost`, không cần khai báo `allowedDevOrigins`. Đã chạy thử ngày 22/12/2026 (G1-11); các bước nằm trong `README.md`.

Quy ước giá trị: worktree thứ `n` (thư mục chính là `n = 0`) cộng `10 × n` vào mỗi cổng.

| Nơi chạy | `COMPOSE_PROJECT_NAME` | `FRONTEND_PORT` | `BACKEND_PORT` | `POSTGRES_PORT` | Mở bằng |
|---|---|---|---|---|---|
| Thư mục chính | `finora` | `3000` | `8080` | `5432` | `http://localhost:3000` |
| Worktree 1 (ví dụ `budget`) | `finora-budget` | `3010` | `8090` | `5442` | `http://budget.localhost:3010` |
| Worktree 2 (ví dụ `savings`) | `finora-savings` | `3020` | `8100` | `5452` | `http://savings.localhost:3020` |

Sau khi tạo worktree: chép `.env` từ thư mục chính, sửa 4 giá trị trên, hai cổng `MAILPIT_*` (cũng cộng `10 × n`) và `APP_BASE_URL`, rồi `docker compose up -d` trong worktree (tạo database riêng, rỗng; Flyway tự chạy migration khi backend khởi động). Xoá worktree xong thì `docker compose down -v` trong worktree đó trước, để không còn container và volume mồ côi.

---

## 14. Chiến lược kiểm thử

### 14.1. Backend

- **Unit test (JUnit + Mockito)**: hàm thuần và service có phụ thuộc mock: sinh bút toán, `RecurrenceCalculator`, `DateRange`, đánh giá mức ngân sách, chuyển trạng thái mục tiêu, kiểm tra quy tắc giao dịch, parse/serialize tiền.
- **Integration test (Testcontainers PostgreSQL 17)**: `@SpringBootTest` + MockMvc, migration Flyway thật, `MutableClock`. Bắt buộc cho sổ cái/số dư, cô lập dữ liệu, chống trùng, giao dịch định kỳ (`testing.md`). Sau mỗi kịch bản sổ cái chạy truy vấn đối soát.
- **Test đồng thời**: dùng `ExecutorService` + `CountDownLatch` gửi nhiều request song song.
- Không dùng `double`/`float` trong test; so sánh tiền bằng `compareTo` hoặc chuỗi.
- Mỗi lỗi nghiệp vụ tài chính sửa xong có test tái hiện.

### 14.2. Frontend

- **Vitest + Testing Library**: `lib/money.ts`, `lib/date.ts`, `api-client` (CSRF, ánh xạ lỗi), schema Zod, component form (validate, hiển thị lỗi), trạng thái loading/empty/error.
- **Playwright**: luồng end-to-end chạy với backend thật (profile `local`, DB sạch): đăng ký → tạo ví → tạo giao dịch → xem dashboard; xoá và hoàn tác; chế độ sáng/tối; viewport điện thoại.

### 14.3. Kịch bản bắt buộc (từ PRD §27)

Mỗi test ghi mã kịch bản ở chú thích, tìm bằng `grep -rn "T-TX-6" backend/src/test frontend/tests`.

| # | Kịch bản | Loại test |
|---|---|---|
| **Xác thực** | | |
| T-AUTH-1 | Đăng ký thành công tạo người dùng, preferences, 17 danh mục mặc định | integration |
| T-AUTH-2 | Đăng ký email trùng (khác hoa thường) → `409 EMAIL_ALREADY_USED` | integration |
| T-AUTH-3 | Đăng nhập đúng → có session; sai → `401 INVALID_CREDENTIALS` như nhau cho email không tồn tại | integration |
| T-AUTH-4 | Mọi endpoint không công khai trả `401` khi không có session; request ghi thiếu CSRF → `403` | integration |
| T-AUTH-5 | (Quét tự động trong `EndpointSweepTest`: endpoint hay trường `...Id` mới mà chưa khai báo thì test hỏng) Người dùng B đọc/sửa/xoá ví, danh mục, giao dịch, ngân sách, mục tiêu, quy tắc của A → `404`; tham chiếu ví của A trong body → `404` | integration |
| T-AUTH-6 | Đặt lại mật khẩu: token đúng thành công và huỷ mọi session; token hết hạn (Clock +31 phút) hoặc đã dùng bị từ chối | integration |
| T-AUTH-7 | Rate limit đăng nhập trả `429`; `X-Finora-Client-IP` không kèm khoá đúng bị bỏ qua | integration |
| T-AUTH-8 | Mật khẩu có dấu dài hơn 72 byte → `400`, không phải `500` | integration |
| **Giao dịch và sổ cái** | | |
| T-TX-1 | `INCOME` tăng, `EXPENSE` giảm số dư ví | integration |
| T-TX-2 | `TRANSFER` giảm ví nguồn, tăng ví đích; tổng tài sản không đổi | integration |
| T-TX-3 | Sửa giao dịch: đổi số tiền, đổi ví, đổi loại (`EXPENSE` → `TRANSFER` → `INCOME`) đều cho số dư đúng | integration |
| T-TX-4 | Xoá hoàn nguyên số dư; hoàn tác áp dụng lại; hoàn tác khi ví đã lưu trữ vẫn được | integration |
| T-TX-5 | Gửi lặp cùng `clientRequestId` (tuần tự và song song) chỉ tạo một giao dịch | integration |
| T-TX-6 | 50 thao tác đồng thời trên cùng vài ví: không deadlock, đối soát rỗng | integration |
| T-TX-7 | Quy tắc hợp lệ: danh mục sai loại, `TRANSFER` cùng ví, ví/danh mục lưu trữ, tạo `ADJUSTMENT` qua `/transactions` đều bị chặn | integration |
| T-TX-8 | Số dư đầu kỳ và điều chỉnh số dư tạo `ADJUSTMENT` đúng chênh lệch | integration |
| T-TX-9 | Xoá ví có giao dịch bị chặn; ví chỉ có số dư đầu kỳ và giao dịch đã xoá mềm thì xoá được | integration |
| T-TX-10 | Đổi tên ví đồng thời với tạo giao dịch trên ví đó: số dư không bị ghi đè, đối soát rỗng | integration |
| T-TX-11 | Điều chỉnh số dư gửi lặp song song: cả hai trả cùng một bản ghi | integration |
| **Ngân sách** | | |
| T-BUD-1 | Đã chi chỉ tính `EXPENSE` đúng danh mục, mọi ví, trong kỳ; không tính `TRANSFER`/`ADJUSTMENT`/đã xoá | integration |
| T-BUD-2 | Kỳ tuần bắt đầu thứ Hai; tháng, năm đúng ranh giới theo giờ VN | unit |
| T-BUD-3 | Thông báo 80% và 100% mỗi ngưỡng đúng một lần mỗi kỳ, kỳ mới thông báo lại | integration |
| T-BUD-4 | Không tạo được hai ngân sách cùng danh mục/cùng loại kỳ; ngân sách tổng cũng vậy | integration |
| **Tiết kiệm** | | |
| T-SAV-1 | Góp tăng số dư ví tiết kiệm và tiến độ; xuất hiện như `TRANSFER`; không vào chi tiêu; tổng tài sản không đổi | integration |
| T-SAV-2 | Góp gửi lặp chỉ ghi một lần | integration |
| T-SAV-3 | Không thể làm ví tiết kiệm âm qua: rút, `TRANSFER`, `EXPENSE`, `ADJUSTMENT`, sửa giảm lần góp, xoá lần góp, hoàn tác xoá một lần rút | integration |
| T-SAV-4 | Sửa/xoá/hoàn tác giao dịch góp từ màn Giao dịch: `goal_contributions` và tiến độ cập nhật đúng; đổi ví làm gỡ bản ghi góp | integration |
| T-SAV-5 | Đạt mục tiêu → `COMPLETED` + một thông báo; rút xuống dưới vẫn `COMPLETED`; mở lại hoặc nâng số tiền mục tiêu → `IN_PROGRESS` | integration |
| **Định kỳ** (A29, `MutableClock`) | | |
| T-REC-1 | Chạy bộ lập lịch 2 lần liên tiếp và 4 luồng song song: không giao dịch/log trùng | integration |
| T-REC-2 | Ngừng hoạt động 40 ngày: quy tắc `DAILY` và `MONTHLY` được bù mỗi kỳ đúng một lần | integration |
| T-REC-3 | Tạm dừng không tạo kỳ; tiếp tục không bù | integration |
| T-REC-4 | `CONFIRM`: hết hạn khi kỳ kế tiếp đến hạn (`DAILY`) và sau 7 ngày (`MONTHLY`); hết hạn không tạo giao dịch; xác nhận sau hết hạn bị từ chối | integration |
| T-REC-5 | Ngày 29–31 và 29/02 (năm nhuận và không nhuận) | unit + integration |
| T-REC-6 | Ví/danh mục lưu trữ → `FAILED` có lý do và thông báo | integration |
| T-REC-7 | Một quy tắc lỗi bất ngờ không chặn quy tắc khác và không lặp vô hạn trong một lượt chạy | integration |
| T-REC-8 | `confirm` chạy đồng thời với bộ lập lịch trên cùng quy tắc: không deadlock, không trùng | integration |
| T-NOTI-1 | Ghi thông báo trùng `dedup_key` hai lần: không lỗi, chỉ có một dòng | integration |
| **Báo cáo** | | |
| T-REP-1 | Tổng thu = tổng `INCOME`, tổng chi = tổng `EXPENSE`; `TRANSFER`/`ADJUSTMENT` không có trong tổng | integration |
| T-REP-2 | Giao dịch ngày 31/12 và 01/01 rơi đúng kỳ khi `Clock` ở 23:30 và 00:30 giờ VN | integration |
| T-REP-3 | Dashboard, báo cáo và file Excel cho cùng một bộ lọc trả cùng số | integration |
| T-REP-4 | PDF chứa đúng chuỗi tiếng Việt có dấu (trích văn bản bằng PDFBox trong test) | integration |
| **Giao diện** | | |
| T-UI-1 | Chuyển Sáng/Tối/Theo hệ thống, lưu lại sau khi tải lại trang | Playwright |
| T-UI-2 | Luồng chính trên viewport 375px, 768px, 1280px không vỡ bố cục | Playwright |
| T-UI-3 | Luồng chính end-to-end: đăng ký → ví → giao dịch → xoá/hoàn tác → dashboard → báo cáo | Playwright |

### 14.4. Đo hiệu năng

Dữ liệu mẫu và script đo nằm trong `backend/perf/`: 50.000 giao dịch của một người dùng, thêm 20 người dùng khác mỗi người 5.000. **Chỉ chạy với database riêng**; `seed.sql` từ chối chạy nếu tên database không chứa `perf`.

```bash
# ở backend/, thay <postgres> bằng tên container PostgreSQL
docker exec <postgres> psql -U finora -d postgres -c "CREATE DATABASE finora_perf"
SPRING_PROFILES_ACTIVE=local BACKEND_PORT=8081 DB_URL=jdbc:postgresql://localhost:5432/finora_perf ./gradlew bootRun
node perf/measure.mjs register                                                  # ở terminal khác
docker exec -i <postgres> psql -U finora -d finora_perf < perf/seed.sql
node perf/measure.mjs
# đo xong: tắt backend rồi DROP DATABASE finora_perf
```

Kết quả ngày 24/12/2026 trên máy phát triển (p50/p95 của 20 lần gọi tuần tự, tính bằng ms, đo từ client):

| API | p50 | p95 |
|---|---|---|
| Tổng quan tháng này / 5 năm | 35 / 99 | 52 / 145 |
| Danh sách giao dịch: trang đầu / trang 2000 / tìm theo chữ | 27 / 43 / 38–42 | 36 / 49 / 47 |
| 13 ngân sách / lịch sử 12 kỳ | 19 / 16 | 21 / 18 |
| Báo cáo thu chi, danh mục, dòng tiền 5 năm | 26–55 | 28–61 |
| Báo cáo theo ví 1 năm / 5 năm | 64 / 97 | 69 / 108 |
| Các API đọc còn lại | 11–46 | 12–50 |
| Ghi một giao dịch | 25 | 32 |

Xuất danh sách 9.034 giao dịch: Excel 0,8 giây, PDF 8,3 giây.

- Truy vấn mức dùng ngân sách từng dùng `LEFT JOIN`. Khi bảng chưa được `VACUUM`, PostgreSQL có thể đọc mọi khoản chi của người dùng cho từng ngân sách (51 ms, trang Ngân sách p50 66 ms). Đã đổi sang truy vấn con để mỗi kỳ luôn chỉ đọc đúng khoảng ngày của nó (`DATABASE.md` §6.5).
- N+1: `QueryCountTest` kiểm tra số câu SQL của các API danh sách, chi tiết và báo cáo không tăng theo số dòng. Thêm API trả danh sách thì thêm vào test này.

---

## 15. Điểm đã duyệt (22/12/2026)

1. Package gốc `vn.finora`.
2. Session hết hạn sau 7 ngày không hoạt động, vẫn giữ khi đóng trình duyệt, không có ô chọn "ghi nhớ đăng nhập".
3. Không gọi backend từ Server Component trong MVP.
4. Reverse proxy (Caddy hoặc Nginx) trên VPS để có TLS.
5. Lịch các job nền (03:00, 03:15, 03:30) và chạy bộ lập lịch ở phút thứ 5 mỗi giờ.
6. Sao lưu `pg_dump` hằng ngày ra lưu trữ ngoài VPS.
7. Quy ước cổng cho worktree (cộng `10 × n`) và mở mỗi worktree bằng `<tên>.localhost` (§13.1).
