# Finora: Lộ trình phát triển

> Nguồn: `docs/PRD.md` §26 (giai đoạn), §27 (tiêu chí nghiệm thu), Phần XI (Định nghĩa hoàn thành).
> **Không có hạn chót** (A22). Giai đoạn đi theo thứ tự phụ thuộc; mỗi giai đoạn kết thúc bằng một bản chạy được.
> Mã test (`T-TX-1`...) tham chiếu `ARCHITECTURE.md` §14.3.

---

## 1. Cách đọc

- Mỗi việc có mã `G<giai đoạn>-<số>` và vừa sức **một phiên làm việc** (một thay đổi review được, có test đi kèm).
- ⛓ **Tuần tự**: phải xong các việc ghi ở cột "Cần trước" mới bắt đầu.
- ∥ **Song song**: làm song song được với các việc ∥ khác cùng giai đoạn khi phần "Cần trước" đã xong (ví dụ một phiên backend và một phiên frontend).
- "BE" = backend, "FE" = frontend, "Hạ tầng" = cấu hình, deploy.
- Một việc chỉ xong khi đạt **Định nghĩa hoàn thành** (PRD Phần XI) ở mức áp dụng được cho việc đó:

| # | Tiêu chí |
|---|---|
| D1 | Frontend đã hoàn thiện |
| D2 | Backend API hoạt động, khớp `API_SPECIFICATION.md` |
| D3 | Database được cập nhật bằng migration |
| D4 | Kiểm tra dữ liệu đầy đủ |
| D5 | Phân quyền đã kiểm tra (có test cô lập dữ liệu) |
| D6 | Nghiệp vụ đúng |
| D7 | Có xử lý lỗi (`ProblemDetail`, trạng thái lỗi trên UI) |
| D8 | Có test cho nghiệp vụ quan trọng |
| D9 | Đã kiểm tra giao diện (sáng, tối, điện thoại) |
| D10 | Đã cập nhật tài liệu |

Trước khi báo xong mọi việc: chạy test và lint của phía bị ảnh hưởng (`.claude/rules/commands.md`).

---

## 2. Sơ đồ phụ thuộc giai đoạn

```mermaid
flowchart LR
    G1[GĐ1 Nền tảng] --> G2[GĐ2 Xác thực & lõi]
    G2 --> G3[GĐ3 Ví & giao dịch]
    G3 --> G4[GĐ4 Dashboard]
    G3 --> G5[GĐ5 Ngân sách & tiết kiệm]
    G4 --> G6[GĐ6 Định kỳ, báo cáo, thông báo]
    G5 --> G6
    G6 --> G7[GĐ7 Kiểm thử & tối ưu]
    G7 --> G8[GĐ8 Triển khai & thử nghiệm]
```

GĐ4 và GĐ5 làm song song được sau GĐ3. Phần "service tính toán chung" (G4-1) nên xong trước G5-2 để ngân sách dùng lại.

---

## 3. Giai đoạn 1: Lên kế hoạch và nền tảng

**Mục tiêu**: tài liệu thiết kế được duyệt; khung frontend/backend chạy được; chứng minh rewrite `/api` + cookie session + CSRF hoạt động qua Vercel (A28, A41).

Đã xong: PRD, `CLAUDE.md`, `.claude/rules/`, 5 tài liệu thiết kế (prompt 01), G1-1 (duyệt ngày 22/12/2026, PRD A30–A39), G1-2 đến G1-12 (22/12/2026). Giai đoạn 1 hoàn thành. Giai đoạn 2: G2-1 đến G2-10 (22/12/2026), G2-11 (24/12/2026), trừ ảnh đại diện của G2-6. Giai đoạn 3: G3-1 đến G3-13 (23/12/2026), hoàn thành. Giai đoạn 4: G4-1 đến G4-5 (23/12/2026), hoàn thành. Giai đoạn 5: G5-1 đến G5-9 (23/12/2026), hoàn thành. Giai đoạn 6: G6-1 đến G6-13 (24/12/2026), hoàn thành. Giai đoạn 7: G7-1 đến G7-6 (24/12/2026), hoàn thành.

| Mã | Việc | Phía | Cần trước | |
|---|---|---|---|---|
| G1-1 | (Đã xong) Duyệt các điểm chờ trong 5 tài liệu, cập nhật Phụ lục A của PRD | Tài liệu | | ⛓ |
| G1-2 | (Đã xong) `docker-compose.yml` (PostgreSQL 17) với cổng `${POSTGRES_PORT:-5432}`, không `container_name`, tên project từ `COMPOSE_PROJECT_NAME`; `.env.example` có `COMPOSE_PROJECT_NAME`, `POSTGRES_PORT`, `BACKEND_PORT`, `FRONTEND_PORT`, `APP_BASE_URL`, `PROXY_SHARED_SECRET` (`ARCHITECTURE.md` §13); `.gitignore`; `README.md` hướng dẫn chạy | Hạ tầng | G1-1 | ⛓ |
| G1-3 | (Đã xong) Khởi tạo backend: Gradle Kotlin DSL, Java 21, Spring Boot 4, các dependency đã duyệt (cố định phiên bản; Spring Session thêm ở G1-4, Spring Security ở G1-8, thư viện khác khi dùng tới), cấu trúc package `vn.finora`, profile `local/test/prod`, `AppClock`; đọc `../.env` qua `spring.config.import`, `server.port` từ `BACKEND_PORT`, URL DB local từ `POSTGRES_PORT` | BE | G1-2 | ∥ |
| G1-4 | (Đã xong) Flyway + `V1__spring_session.sql`; base class integration test Testcontainers; test "migration chạy được" | BE | G1-3 | ⛓ |
| G1-5 | (Đã xong) `common/error`: `ErrorCode`, `ApiException`, `GlobalExceptionHandler`, `TraceIdFilter`; `PageResponse`; Jackson tiền dạng chuỗi | BE | G1-3 | ∥ |
| G1-6 | (Đã xong) Khởi tạo frontend: Next.js App Router, TypeScript strict, Tailwind, shadcn/ui, TanStack Query, ESLint, Vitest, Playwright; `globals.css` với token `UI_GUIDELINES.md` §2; font Be Vietnam Pro; `scripts/next.mjs` đọc `../.env` (cổng `FRONTEND_PORT`, `BACKEND_URL` mặc định theo `BACKEND_PORT`), Playwright lấy `baseURL` từ `.env` | FE | G1-2 | ∥ |
| G1-7 | (Đã xong) `lib/api-client.ts` (CSRF, `ApiError` từ `ProblemDetail`), `lib/money.ts`, `lib/date.ts` + unit test | FE | G1-6 | ∥ |
| G1-8 | (Đã xong, đăng nhập giả đã xoá ở G2-3) Spike bảo mật: Spring Security tối thiểu với session JDBC, CSRF cookie, `GET /auth/csrf`, một endpoint mẫu cần đăng nhập và một đăng nhập giả; rewrite trong `next.config.ts`; `proxy.ts` gắn IP client và khoá proxy (`ARCHITECTURE.md` §5.1); trang thử gọi được | BE + FE | G1-4, G1-5, G1-7 | ⛓ |
| G1-9 | (Đã xong, A41) Deploy spike: frontend lên Vercel, backend profile `prod,spike` trên máy phát triển qua Cloudflare Tunnel tạm (thay cho VPS); kiểm tra cookie `Secure`/`HttpOnly`/`SameSite`, CSRF, backend nhận đúng IP client và bỏ qua IP giả khi gọi thẳng, đăng xuất huỷ session | Hạ tầng | G1-8 | ⛓ |
| G1-10 | (Đã xong) Wireframe mức thấp cho các màn hình `UI_GUIDELINES.md` §10 (ảnh hoặc trang tĩnh), dựng `AppShell` rỗng theo design system. Các bản phác đã được thay hết bằng trang thật | FE | G1-6 | ∥ |
| G1-11 | (Đã xong) Thử chạy song song: tạo một worktree thử trong `.claude/worktrees/`, đặt `.env` theo quy ước `ARCHITECTURE.md` §13.1, chạy cả thư mục chính và worktree cùng lúc (PostgreSQL, backend, frontend), đăng nhập ở cả hai qua `localhost` và `<tên>.localhost`; ghi các bước vào README rồi xoá worktree (`docker compose down -v` trước) | Hạ tầng | G1-8 | ∥ |
| G1-12 | (Đã xong) GitHub Actions chạy test backend, frontend và e2e cho mỗi pull request; bảo vệ nhánh `main`; quy trình nhánh trong `.claude/rules/git-workflow.md` | Hạ tầng | G1-8 | ∥ |

**Phụ thuộc**: không.

**Tiêu chí hoàn thành**:

- 5 tài liệu được duyệt; Phụ lục A cập nhật.
- `docker compose up -d`, `./gradlew test`, `pnpm lint`, `pnpm typecheck`, `pnpm test` đều chạy được trên máy sạch theo README.
- Trên môi trường giống production: đăng nhập thử → gọi endpoint mẫu thành công qua rewrite; request ghi thiếu CSRF bị `403`; đăng xuất xong gọi lại bị `401`. **Bắt buộc đạt trước khi sang GĐ2.** Đã đạt ngày 22/12/2026, kết quả ở `ARCHITECTURE.md` §5.1.
- Không còn cổng hay tên project nào hard-code ngoài `.env` (tìm `3000`, `8080`, `5432` trong repo chỉ thấy ở `.env.example`, giá trị mặc định trong cấu hình và tài liệu). Hai worktree chạy cùng lúc được, mỗi bên một database, đăng nhập bên này không làm mất phiên bên kia (G1-11). Đây là điều kiện để dùng agent team ở các giai đoạn sau.
- D3, D7, D10.

**Test bắt buộc**: migration chạy trên Testcontainers; `GlobalExceptionHandler` trả đúng `ProblemDetail`; serializer tiền; `api-client` gửi CSRF và ánh xạ lỗi; kiểm thử thủ công spike và lần chạy hai worktree song song có ghi lại kết quả trong README.

---

## 4. Giai đoạn 2: Xác thực và thiết lập lõi

**Mục tiêu**: xác thực hoàn chỉnh, cô lập dữ liệu người dùng hoạt động, danh mục và tuỳ chọn mặc định được tạo khi đăng ký.

| Mã | Việc | Phía | Cần trước | |
|---|---|---|---|---|
| G2-1 | (Đã xong) `V2__users_and_auth.sql`; entity `User`, `UserPreferences`, `PasswordResetToken` | BE | GĐ1 | ⛓ |
| G2-2 | (Đã xong) `V3__wallets_and_categories.sql` (cần cho danh mục mặc định); entity `Wallet`, `Category`; `DefaultCategories` | BE | G2-1 | ⛓ |
| G2-3 | (Đã xong) Đăng ký, đăng nhập, đăng xuất, `/auth/me`; tạo preferences + 17 danh mục trong một transaction; `@AuthenticatedUserId`; xoá đăng nhập giả: package `vn.finora.spike`, dòng `/spike/login` trong `SecurityConfig`, trang `/spike`, `session-spike.spec.ts`, profile `spike` trong `IntegrationTest` và `playwright.config.ts` | BE | G2-2 | ⛓ |
| G2-4 | (Đã xong) Rate limit (Bucket4j) cho login/register/forgot/reset, IP client theo khoá proxy (`ARCHITECTURE.md` §5.1) | BE | G2-3 | ∥ |
| G2-5 | (Đã xong) Quên/đặt lại mật khẩu: token hash, hạn 30 phút, email SMTP sau commit (mẫu Thymeleaf), huỷ toàn bộ session | BE | G2-3 | ∥ |
| G2-6 | (Đã xong trừ avatar, chờ có tài khoản R2) Hồ sơ: `PUT /users/me`, đổi mật khẩu (huỷ session khác), avatar lên R2 (kiểm tra magic bytes, URL presigned) | BE | G2-3 | ∥ |
| G2-7 | (Đã xong) `GET/PUT /settings` | BE | G2-3 | ∥ |
| G2-8 | (Đã xong) Trang đăng nhập, đăng ký, quên/đặt lại mật khẩu; `proxy.ts` bảo vệ route `(app)`; xử lý `401` toàn cục | FE | G2-3 (hợp đồng API đủ để bắt đầu sớm với mock) | ∥ |
| G2-9 | (Đã xong) `AppShell` đầy đủ (sidebar, topbar, bottom nav, menu người dùng), `ThemeProvider` đồng bộ `settings.theme` | FE | G1-10, G2-7 | ∥ |
| G2-10 | (Đã xong; nút đổi ảnh thêm cùng avatar, chọn ví mặc định thêm ở GĐ3) Trang Hồ sơ và Cài đặt (giao diện, định dạng, thông báo) | FE | G2-6, G2-7, G2-9 | ∥ |
| G2-11 | (Đã xong) Trang giới thiệu | FE | G1-6 | ∥ |

**Phụ thuộc**: GĐ1 (đặc biệt G1-9).

**Tiêu chí hoàn thành**: D1–D10 cho F01 (xác thực, hồ sơ) và F11 (cài đặt, trừ ví mặc định). Người dùng mới đăng ký thấy đủ danh mục mặc định.

**Test bắt buộc**: T-AUTH-1 → T-AUTH-8 (T-AUTH-5 ở mức endpoint hiện có: hồ sơ, cài đặt); unit test sinh/kiểm tra token; Vitest cho form đăng ký/đăng nhập (validate, lỗi `INVALID_CREDENTIALS`); Playwright: đăng ký → đăng xuất → đăng nhập.

---

## 5. Giai đoạn 3: Ví và giao dịch

**Mục tiêu**: hệ thống giao dịch tài chính cốt lõi đúng và chắc: sổ cái, số dư, xoá mềm, hoàn tác, chống trùng.

| Mã | Việc | Phía | Cần trước | |
|---|---|---|---|---|
| G3-1 | (Đã xong) API danh mục: CRUD, lưu trữ/khôi phục, quy tắc "Khác", đổi loại, trùng tên | BE | GĐ2 | ∥ |
| G3-2 | (Đã xong) `V4__transactions_and_ledger.sql`; entity `Transaction` (`@SQLRestriction`), `LedgerEntry` | BE | GĐ2 | ⛓ |
| G3-3 | (Đã xong) `LedgerService`: sinh bút toán, khoá ví theo id, cập nhật số dư bằng delta, kiểm tra ví `SAVINGS` không âm; `TransactionLifecycleHook` (chưa có cài đặt) | BE | G3-2 | ⛓ |
| G3-4 | (Đã xong) `TransactionService` tạo + chống gửi lặp (kể cả đồng thời); `POST /transactions`, `GET /transactions/{id}` | BE | G3-3 | ⛓ |
| G3-5 | (Đã xong) Sửa giao dịch (đổi loại/ví/số tiền, `version`), xoá mềm, hoàn tác | BE | G3-4 | ⛓ |
| G3-6 | (Đã xong) `GET /transactions` với lọc, tìm kiếm, sắp xếp whitelist, phân trang | BE | G3-4 | ∥ |
| G3-7 | (Đã xong) API ví: CRUD, số dư đầu kỳ qua `ADJUSTMENT`, điều chỉnh số dư, lưu trữ/khôi phục, quy tắc xoá ví (A8, A26), đổi loại ví | BE | G3-5 | ⛓ |
| G3-8 | (Đã xong) `PurgeDeletedTransactionsJob`, `ReconciliationJob` | BE | G3-5 | ∥ |
| G3-9 | (Đã xong) Trang Danh mục (bộ chọn icon, màu) | FE | G3-1 | ∥ |
| G3-10 | (Đã xong) Trang Danh sách ví, Chi tiết ví (chưa có biểu đồ biến động), dialog tạo/sửa, điều chỉnh số dư, xoá bị chặn | FE | G3-7 | ∥ |
| G3-11 | (Đã xong) Form giao dịch (`MoneyInput`, `WalletSelect`, `CategorySelect`, chuyển tiền) | FE | G3-4 | ∥ |
| G3-12 | (Đã xong) Danh sách giao dịch: bộ lọc trên URL, bảng/danh sách mobile, xoá + `UndoToast` hoàn tác; liên kết "Xem giao dịch" từ trang Danh mục (PRD §7.3) | FE | G3-5, G3-6 | ∥ |
| G3-13 | (Đã xong) Ví mặc định trong Cài đặt và form giao dịch | FE + BE | G3-7, G3-11 | ∥ |

**Phụ thuộc**: GĐ2.

**Tiêu chí hoàn thành**: D1–D10 cho F03, F04, F05. Truy vấn đối soát rỗng sau toàn bộ bộ test. Người dùng tạo ví, ghi thu/chi/chuyển tiền, sửa, xoá, hoàn tác và thấy số dư đúng.

**Test bắt buộc**: T-TX-1 → T-TX-11; T-AUTH-5 mở rộng cho ví, danh mục, giao dịch; unit test hàm sinh bút toán và kiểm tra quy tắc; Vitest cho `TransactionForm` (đổi loại xoá/hiện trường, lỗi theo field) và `MoneyInput`; Playwright: tạo ví → thu → chi → chuyển tiền → xoá → hoàn tác.

---

## 6. Giai đoạn 4: Dashboard

**Mục tiêu**: Dashboard dùng dữ liệu thật, cùng một cách tính với báo cáo sau này.

| Mã | Việc | Phía | Cần trước | |
|---|---|---|---|---|
| G4-1 | (Đã xong) `ReportCalculationService`: tổng số dư, tổng thu/chi, theo danh mục, chuỗi theo bucket, xu hướng tháng; `DateRange` theo giờ VN | BE | GĐ3 | ⛓ |
| G4-2 | (Đã xong) `GET /reports/overview` (chưa có phần ngân sách, bổ sung ở G5-3) | BE | G4-1 | ⛓ |
| G4-3 | (Đã xong) Wrapper biểu đồ `components/charts/` theo `UI_GUIDELINES.md` §6 | FE | GĐ3 | ∥ |
| G4-4 | (Đã xong) Trang Tổng quan: bộ lọc thời gian, 4 KPI, biểu đồ, giao dịch gần đây, cảnh báo ví âm | FE | G4-2, G4-3 | ⛓ |
| G4-5 | Biểu đồ biến động số dư trên Chi tiết ví (thêm `walletMovements` vào `ReportCalculationService`) | FE + BE | G4-1, G4-3 | ∥ |

**Phụ thuộc**: GĐ3.

**Tiêu chí hoàn thành**: D1–D10 cho F02. Số trên Dashboard khớp với tổng tính tay từ dữ liệu test.

**Test bắt buộc**: T-REP-1, T-REP-2 (cho `overview`); unit test `DateRange` (tuần bắt đầu thứ Hai, ranh giới tháng/năm); Vitest cho `KpiCard`, `Money` (dấu, rút gọn); Playwright: lọc "Tháng trước" đổi số liệu.

---

## 7. Giai đoạn 5: Ngân sách và mục tiêu tiết kiệm

**Mục tiêu**: quản lý ngân sách (kỳ lặp, cảnh báo) và mục tiêu tiết kiệm gắn ví `SAVINGS`.

| Mã | Việc | Phía | Cần trước | |
|---|---|---|---|---|
| G5-1 | (Đã xong) `V5__budgets.sql`; CRUD ngân sách, unique một phần, kiểm tra danh mục `EXPENSE`; cài đặt `CategoryUsage` | BE | GĐ3 | ∥ |
| G5-2 | (Đã xong) Tính kỳ hiện tại và lịch sử kỳ, mức dùng gộp không N+1, `level` theo ngưỡng | BE | G5-1, G4-1 | ⛓ |
| G5-3 | (Đã xong) Thêm phần ngân sách vào `/reports/overview` | BE | G5-2 | ∥ |
| G5-4 | (Đã xong) `V6__savings.sql`; CRUD mục tiêu (tạo ví mới hoặc chọn ví có sẵn), huỷ, đánh dấu hoàn thành; chặn xoá và đổi loại ví đang gắn mục tiêu, trả `linkedGoalId` | BE | GĐ3 | ∥ |
| G5-5 | (Đã xong) `GoalContributionHook`: đồng bộ `goal_contributions` khi tạo/sửa/xoá/hoàn tác `TRANSFER`; chuyển trạng thái mục tiêu | BE | G5-4 | ⛓ |
| G5-6 | (Đã xong) `POST .../contributions`, `POST .../withdrawals`, `GET .../contributions` | BE | G5-5 | ⛓ |
| G5-7 | (Đã xong) Trang Ngân sách và chi tiết ngân sách | FE | G5-2 | ∥ |
| G5-8 | (Đã xong) Trang Mục tiêu, chi tiết mục tiêu, dialog góp/rút; ghi chú góp/rút trên form giao dịch | FE | G5-6 | ∥ |
| G5-9 | (Đã xong) Khối tiến độ ngân sách trên Dashboard | FE | G5-3 | ∥ |

Thông báo ngân sách và mục tiêu được nối ở GĐ6 (G6-7).

**Phụ thuộc**: GĐ3; G4-1 cho G5-2.

**Tiêu chí hoàn thành**: D1–D10 cho F06, F07 (trừ phần thông báo).

**Test bắt buộc**: T-BUD-1, T-BUD-2, T-BUD-4; T-SAV-1 → T-SAV-4, T-SAV-5 (phần chuyển trạng thái); T-AUTH-5 mở rộng cho ngân sách, mục tiêu; Playwright: tạo mục tiêu → góp → sửa lần góp từ màn Giao dịch → tiến độ cập nhật.

---

## 8. Giai đoạn 6: Giao dịch định kỳ, báo cáo và thông báo

**Mục tiêu**: bộ lập lịch đúng và không trùng; báo cáo + xuất file; thông báo trong ứng dụng.

| Mã | Việc | Phía | Cần trước | |
|---|---|---|---|---|
| G6-1 | (Đã xong) `V7__recurring.sql`; `RecurrenceCalculator` (thuần) + unit test ngày 29–31, năm nhuận | BE | GĐ5 | ⛓ |
| G6-2 | (Đã xong) CRUD quy tắc, pause/resume, `skip-next`, tính lại `next_run_date` khi sửa; chặn xoá ví và danh mục đang được quy tắc dùng | BE | G6-1 | ⛓ |
| G6-3 | (Đã xong) `RecurringScheduler` + `RecurringOccurrenceProcessor`: `SKIP LOCKED`, mỗi kỳ một transaction, `AUTO`/`CONFIRM`, `FAILED`, bù kỳ lỡ | BE | G6-2 | ⛓ |
| G6-4 | (Đã xong) Hết hạn kỳ chờ, `confirm`, `skip` theo kỳ, lịch sử thực hiện | BE | G6-3 | ⛓ |
| G6-5 | (Đã xong) Bộ test integration định kỳ với `MutableClock` (A29) | BE | G6-4 | ⛓ |
| G6-6 | (Đã xong) `V8__notifications.sql`; `NotificationService` (dedup, tuỳ chọn nhóm); API thông báo; phát thông báo khi đặt lại (G2-5) và đổi mật khẩu (G2-6) | BE | GĐ5 | ∥ |
| G6-7 | (Đã xong) Listener `AFTER_COMMIT`: ngân sách (ngưỡng, kỳ hiện tại), mục tiêu hoàn thành, định kỳ (chờ, hết hạn, lỗi, sắp tới), tài khoản | BE | G6-6, G6-4 | ⛓ |
| G6-8 | (Đã xong) Báo cáo: `income-expense`, `category`, `cash-flow`, `wallet` (phần còn lại, xem G4-5) | BE | G4-1 | ∥ |
| G6-9 | (Đã xong) Xuất Excel (POI) | BE | G6-8 | ∥ |
| G6-10 | (Đã xong) Xuất PDF (Thymeleaf + openhtmltopdf, font tiếng Việt). Đo thời gian qua rewrite Vercel chuyển sang G8-4 | BE | G6-8 | ∥ |
| G6-11 | (Đã xong) Trang Giao dịch định kỳ, chi tiết, khối chờ xác nhận | FE | G6-4 | ∥ |
| G6-12 | (Đã xong) Trang Báo cáo (4 tab, bộ lọc trên URL, xuất file) | FE | G6-8, G6-9, G6-10 | ∥ |
| G6-13 | (Đã xong) `NotificationBell` (hỏi định kỳ 60 giây), trang Thông báo | FE | G6-6 | ∥ |

**Phụ thuộc**: GĐ4, GĐ5.

**Tiêu chí hoàn thành**: D1–D10 cho F08, F09, F10. Bộ test định kỳ chạy ổn định nhiều lần liên tiếp (không flaky).

**Test bắt buộc**: T-REC-1 → T-REC-8; T-NOTI-1; T-BUD-3; T-SAV-5 (thông báo); T-REP-1 → T-REP-4; T-AUTH-5 mở rộng cho quy tắc định kỳ và thông báo; Playwright: tạo quy tắc `CONFIRM` (dữ liệu chuẩn bị sẵn kỳ chờ) → xác nhận với số tiền đã sửa; xuất Excel tải về được.

---

## 9. Giai đoạn 7: Kiểm thử và tối ưu

**Mục tiêu**: bản ứng viên phát hành.

| Mã | Việc | Phía | Cần trước | |
|---|---|---|---|---|
| G7-1 | (Đã xong) Rà soát độ phủ tiêu chí §27: mọi dòng trong `ARCHITECTURE.md` §14.3 có test và đang xanh | BE + FE | GĐ6 | ∥ |
| G7-2 | (Đã xong, trừ upload avatar vì chưa có tính năng, làm cùng G2-6) Kiểm thử bảo mật: quét IDOR qua mọi endpoint có `{id}` và mọi tham chiếu trong body, CSRF, rate limit, header bảo mật, upload avatar độc hại, XSS qua `title`/`note` | BE + FE | GĐ6 | ∥ |
| G7-3 | (Đã xong) Kiểm thử responsive và tiếp cận (375/768/1280px; bàn phím; tương phản; trình đọc màn hình cho form chính) | FE | GĐ6 | ∥ |
| G7-4 | (Đã xong, kết quả ở `ARCHITECTURE.md` §14.4) Hiệu năng: dữ liệu mẫu ~50.000 giao dịch cho một người dùng; `EXPLAIN ANALYZE` các truy vấn `DATABASE.md` §6; kiểm tra N+1 (log số câu SQL mỗi request) | BE | GĐ6 | ∥ |
| G7-5 | (Đã xong) Xử lý lỗi và trạng thái: rà mọi màn hình có đủ loading/empty/error/success; thông điệp cho mọi `code` | FE | GĐ6 | ∥ |
| G7-6 | (Đã xong) Sửa bug tìm được; mỗi lỗi nghiệp vụ tài chính có test tái hiện | BE + FE | G7-1 → G7-5 | ⛓ |

**Phụ thuộc**: GĐ6.

**Tiêu chí hoàn thành**: toàn bộ test xanh; không còn lỗi nghiêm trọng trong luồng chính; danh sách lỗi còn lại đã được phân loại và chấp nhận.

**Test bắt buộc**: toàn bộ `ARCHITECTURE.md` §14.3, đặc biệt T-TX-6 (đồng thời) và T-REC-1 (song song) chạy lặp 20 lần không lỗi; T-UI-1 → T-UI-3.

---

## 10. Giai đoạn 8: Triển khai và thử nghiệm với người dùng

**Mục tiêu**: Finora MVP chạy trực tuyến.

**Đã chuẩn bị (24/12/2026)**: bộ file trong `deploy/`, workflow `Deploy` và hướng dẫn `DEPLOYMENT.md` cho G8-1 đến G8-3, thử bằng `deploy/test/run.sh`. Chưa có việc nào xong, vì còn cần VPS, tên miền, dịch vụ email và R2.

| Mã | Việc | Phía | Cần trước | |
|---|---|---|---|---|
| G8-1 | Môi trường production: PostgreSQL, biến môi trường, quyền file secrets, domain + HTTPS; chạy lại các kiểm tra của G1-9 trên VPS thật (cookie, CSRF, IP client, giả IP khi gọi thẳng, IPv6 qua reverse proxy); thay `BACKEND_URL` và `PROXY_SHARED_SECRET` trên Vercel | Hạ tầng | GĐ7 | ⛓ |
| G8-2 | Sao lưu `pg_dump` hằng ngày ra lưu trữ ngoài VPS; diễn tập khôi phục một lần | Hạ tầng | G8-1 | ∥ |
| G8-3 | Pipeline deploy backend (build, chạy migration, khởi động lại) và frontend (Vercel) | Hạ tầng | G8-1 | ∥ |
| G8-4 | Kiểm thử trên production: chạy lại kịch bản Playwright chính trên domain thật; kiểm tra email đặt lại mật khẩu, avatar R2, bộ lập lịch chạy đúng giờ VN, log; đo thời gian xuất Excel và PDF 10.000 dòng qua rewrite Vercel | Hạ tầng | G8-3 | ⛓ |
| G8-5 | Mời người dùng thử, thu phản hồi (form đơn giản hoặc trao đổi trực tiếp) | | G8-4 | ⛓ |
| G8-6 | Hoàn thiện tài liệu: README vận hành, cập nhật 5 tài liệu theo thực tế | Tài liệu | G8-4 | ∥ |

**Phụ thuộc**: GĐ7.

**Tiêu chí hoàn thành**: 13 mục "Mục tiêu sản phẩm cuối cùng" của PRD làm được trên production; sao lưu đã khôi phục thử thành công.

**Test bắt buộc**: Playwright chạy trên production (tài khoản thử riêng, xoá sau khi chạy); đối soát sổ cái trên production rỗng.

---

## 11. Ngoài MVP

Theo PRD Phần X: trợ lý tài chính AI (giai đoạn sản phẩm 2), PWA, mobile, kết nối ngân hàng, đa tiền tệ, tài chính gia đình, gói thuê bao, gộp ví, chuyển ngân sách dư sang kỳ sau, email/push notification. Không làm trong lộ trình này.

---

## 12. Dependency cần thêm theo giai đoạn

Đã duyệt ở bước 1 (`tech-stack.md`: cố định phiên bản khi thêm).

| Dependency | Giai đoạn | Dùng cho |
|---|---|---|
| Spring Boot starters: web, security, data-jpa, validation, session-jdbc, mail, thymeleaf; Flyway; PostgreSQL driver; springdoc-openapi | 1–2 | Nền tảng |
| Testcontainers PostgreSQL | 1 | Integration test |
| Bucket4j | 2 | Rate limit |
| AWS SDK v2 S3 | 2 | Avatar trên R2 |
| Apache POI | 6 | Xuất Excel |
| openhtmltopdf | 6 | Xuất PDF (kèm PDFBox, dùng lại trong test T-REP-4) |
| FE: next-themes, sonner, date-fns (locale `vi`) | 1–2 | Giao diện tối, toast, ngày |
