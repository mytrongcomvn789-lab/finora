# CLAUDE.md

Hướng dẫn cho Claude Code khi làm việc trong repo này.

## Tổng quan dự án

**Finora** là website quản lý tài chính cá nhân cho người Việt, chỉ dùng tiền VND. Các module: xác thực, dashboard, ví, danh mục, giao dịch, ngân sách, mục tiêu tiết kiệm, giao dịch định kỳ, báo cáo/xuất file, thông báo, cài đặt.

- Yêu cầu sản phẩm: [docs/PRD.md](docs/PRD.md). **Phụ lục A** của PRD ghi các quyết định thiết kế đã chốt, phải tuân theo. Không tự đặt ra quy tắc nghiệp vụ mới; gặp chỗ PRD chưa rõ thì hỏi.
- Đây là dự án cá nhân, không có hạn chót. Ưu tiên làm đúng và chắc hơn làm nhanh.
- Mọi tài liệu trong `docs/` viết bằng **tiếng Việt**. Định danh kỹ thuật (tên bảng, enum, endpoint, tên class) giữ tiếng Anh.

## Tech stack

- **Frontend**: Next.js (App Router) + TypeScript (strict), Tailwind CSS, shadcn/ui, TanStack Query, React Hook Form + Zod, Recharts, lucide-react. Package manager **pnpm**.
- **Backend**: Java 21, Spring Boot 3, Spring Security + Spring Session JDBC, Spring Data JPA/Hibernate, Bean Validation, Flyway, springdoc-openapi. Build bằng **Gradle (Kotlin DSL)**.
- **Database**: PostgreSQL.
- **Test**: JUnit 5 + Mockito + Testcontainers (backend); Vitest + Testing Library + Playwright (frontend).
- **Hạ tầng**: Docker Compose cho local; frontend deploy Vercel, backend deploy VPS.

Phiên bản các thư viện được cố định trong `build.gradle.kts` và `package.json`. Không thêm dependency mới nếu chưa cần; hỏi trước khi thêm thư viện lớn.

## Cấu trúc thư mục

```
finora/
├── CLAUDE.md
├── README.md
├── .gitignore
├── .env.example                # mẫu biến môi trường, không chứa giá trị thật
├── docker-compose.yml          # PostgreSQL (và các dịch vụ phụ) cho local
├── docs/
│   ├── PRD.md
│   ├── ARCHITECTURE.md
│   ├── DATABASE.md             # ERD (Mermaid) + mô tả bảng
│   ├── API_SPECIFICATION.md
│   ├── UI_GUIDELINES.md
│   ├── DEVELOPMENT_ROADMAP.md
│   └── prompts/                # các prompt dùng để giao việc cho Claude Code
├── frontend/                   # Next.js
│   └── src/
│       ├── app/
│       │   ├── (marketing)/    # trang giới thiệu
│       │   ├── (auth)/         # đăng nhập, đăng ký, quên/đặt lại mật khẩu
│       │   └── (app)/          # khu vực đã đăng nhập
│       ├── components/
│       │   ├── ui/             # component shadcn đã chỉnh theo design system
│       │   └── <feature>/
│       ├── features/<feature>/ # hooks TanStack Query, schema Zod, API client theo module
│       └── lib/                # money.ts, date.ts, api-client.ts
├── backend/                    # Spring Boot
│   └── src/main/java/.../finora/
│       ├── common/             # exception handler, ProblemDetail, money, time, security utils
│       ├── config/
│       └── <module>/           # auth, user, wallet, category, transaction, ledger, budget,
│                               # savings, recurring, report, notification, settings
│           ├── controller/
│           ├── service/
│           ├── repository/
│           ├── entity/
│           └── dto/
│   └── src/main/resources/db/migration/   # Flyway: V1__init.sql, V2__...
└── design-reference/           # ảnh tham khảo design, chỉ có trên máy, không commit
```

Backend tổ chức **theo module nghiệp vụ** (package-by-feature); bên trong mỗi module tách controller/service/repository/entity/dto.

## Lệnh thường dùng

```bash
docker compose up -d                 # chạy PostgreSQL local

# backend/
./gradlew bootRun                    # chạy API (http://localhost:8080)
./gradlew test                       # unit + integration test (cần Docker cho Testcontainers)
./gradlew build

# frontend/
pnpm install
pnpm dev                             # http://localhost:3000, /api được rewrite sang backend
pnpm lint
pnpm typecheck
pnpm test                            # Vitest
pnpm test:e2e                        # Playwright
```

Trước khi báo xong một thay đổi: chạy test và lint của phía bị ảnh hưởng.

## Quy tắc nghiệp vụ bắt buộc

- **Tiền**: `BigDecimal` trong Java, `NUMERIC(19,2)` trong DB. **Không bao giờ dùng `double`/`float`** (kể cả trong test). Trong JSON, tiền là **chuỗi** (`"1250000.00"`). Frontend không làm phép tính tài chính quan trọng; chỉ định dạng hiển thị.
- **Chỉ VND** trong MVP; vẫn có cột `currency` mặc định `'VND'`.
- **Sổ cái**: mọi thay đổi số dư đi qua `ledger_entries`.
  - `INCOME` sinh +1 bút toán, `EXPENSE` −1, `TRANSFER` −nguồn/+đích, `ADJUSTMENT` ±1.
  - `wallets.current_balance` là cache, cập nhật trong **cùng DB transaction**. Khoá các ví liên quan (`SELECT ... FOR UPDATE`) theo thứ tự id.
  - Sửa hoặc xoá giao dịch: xoá bút toán cũ, tạo lại bút toán mới. Dùng một service chung cho mọi loại giao dịch, không viết logic cộng/trừ riêng ở từng nơi.
- **Thu/chi**: báo cáo, dashboard và ngân sách chỉ tính `INCOME`/`EXPENSE`. `TRANSFER` và `ADJUSTMENT` không bao giờ được tính là thu hay chi. Dashboard, báo cáo và file xuất dùng chung một service tính toán.
- **Tiết kiệm**:
  - Mỗi mục tiêu gắn 1 ví `SAVINGS`, tiến độ = số dư ví đó.
  - Góp và rút là `TRANSFER`, kèm bản ghi `goal_contributions` luôn đi theo giao dịch (sửa, xoá, hoàn tác).
  - Ví `SAVINGS` **không được âm**; kiểm tra điều này trong service sổ cái chung, không chỉ ở màn Mục tiêu. Ví thường vẫn được âm.
- **Cô lập dữ liệu**: người dùng hiện tại lấy từ session, không bao giờ lấy từ request body/param. Mọi truy vấn repository đều lọc theo `userId`, kể cả `findById`, update, delete. Trả 404 (không phải 403) khi tài nguyên không thuộc người dùng.
- **Chống trùng**: tạo giao dịch/đóng góp nhận `clientRequestId` (UUID), unique `(user_id, client_request_id)`. Giao dịch định kỳ unique `(recurring_transaction_id, scheduled_date)`.
- **Xoá giao dịch** là xoá mềm (`deleted_at`, `@SQLRestriction`), cho phép hoàn tác.
- **Thời gian**: `TIMESTAMPTZ` cho thời điểm, `DATE` cho ngày giao dịch. Mọi khoảng "hôm nay/tuần/tháng" tính theo `Asia/Ho_Chi_Minh`, tuần bắt đầu thứ Hai. Dùng `Clock` được inject để test được.
- Nghiệp vụ nhiều bước phải nằm trong `@Transactional` ở tầng service.

## Quy ước backend

- Tầng rõ ràng: Controller (HTTP, validate) → Service (nghiệp vụ, transaction) → Repository → Entity. Controller không gọi repository trực tiếp.
- Không trả entity ra API; dùng DTO (Java `record`). Mapping viết tay hoặc MapStruct.
- Validate input bằng Bean Validation (`@Valid`) và kiểm tra nghiệp vụ trong service.
- Xử lý lỗi tập trung bằng `@RestControllerAdvice`, trả `ProblemDetail` (RFC 9457) kèm mã lỗi nghiệp vụ và thông báo tiếng Việt.
- API dưới `/api/v1`, danh sách phân trang `page`/`size`/`sort`.
- Thay đổi schema **chỉ qua migration Flyway mới**; không sửa migration đã merge.
- Xác thực bằng session (Spring Session JDBC), cookie HttpOnly `SameSite=Lax`, bật CSRF; rate limit cho login/register/forgot-password.
- Secrets (DB, SMTP, R2) chỉ lấy từ biến môi trường; không hard-code, không commit `.env`. Thêm biến mới thì cập nhật `.env.example`.
- Test:
  - Unit test service bằng Mockito.
  - Integration test với Testcontainers PostgreSQL cho sổ cái/số dư, cô lập dữ liệu, chống trùng và giao dịch định kỳ.
  - Mỗi lỗi nghiệp vụ tài chính sửa xong phải có test tái hiện.

## Quy ước frontend

- TypeScript strict, không dùng `any`.
- Dữ liệu server qua TanStack Query; form bằng React Hook Form + Zod. Schema Zod khớp với DTO backend.
- Gọi API qua `lib/api-client.ts` (đường dẫn tương đối `/api/v1/...`, tự gửi CSRF token).
- Component tên PascalCase, file kebab-case (`transaction-table.tsx`). Gộp class bằng `cn()`; biến thể dùng `cva`.
- Mỗi màn hình có đủ trạng thái loading, empty, error và phản hồi khi thao tác thành công.
- Tiền hiển thị bằng `Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })` → `1.250.000 ₫`. Số lớn trên dashboard có thể rút gọn (`1,2 tr`, `3,5 tỷ`). Ngày dạng `21/12/2026`, gần thì dùng "Hôm nay", "Hôm qua".
- Giao diện tiếng Việt; chuỗi UI gom vào một chỗ.

---

## Design system

Chi tiết đầy đủ sẽ nằm trong `docs/UI_GUIDELINES.md`; phần dưới là tóm tắt bắt buộc.

Lấy cảm hứng từ ảnh tham khảo (`design-reference/workos-authkit.png`, chỉ có trên máy): **tối giản, nền trắng, chữ đậm gần đen, một màu nhấn indigo, nhiều khoảng trắng, đường kẻ mảnh, bóng đổ rất nhẹ**. Chỉ lấy phong cách, không sao chép logo, nội dung hay bố cục của trang đó.

### Màu sắc

Định nghĩa bằng CSS variables trong `globals.css` (light và `.dark`), map vào Tailwind. Không hard-code mã màu trong component.

| Token | Sáng | Tối | Dùng cho |
|---|---|---|---|
| `--background` | `#FFFFFF` | `#111113` | Nền trang |
| `--surface` | `#F9F9FB` | `#18181B` | Card, sidebar, nền phụ |
| `--foreground` | `#18181B` | `#F4F4F5` | Chữ chính, nút primary trong app |
| `--muted-foreground` | `#656B8A` | `#A1A1AA` | Mô tả, phụ đề |
| `--subtle` | `#9CA0B3` | `#71717A` | Placeholder, trục biểu đồ |
| `--border` | `#E8EAED` | `#27272A` | Viền, đường chia |
| `--accent` | `#6366F1` | `#6366F1` | CTA, link, trạng thái active, focus ring |
| `--accent-hover` | `#5558E8` | `#818CF8` | Hover của accent |
| `--accent-soft` | `#EEF0FF` | `#1E1B4B` | Nền badge, highlight |
| `--income` | `#16A34A` | `#22C55E` | Số tiền thu |
| `--expense` | `#DC2626` | `#EF4444` | Số tiền chi, vượt ngân sách |
| `--warning` | `#D97706` | `#F59E0B` | Ngân sách ≥ 80% |
| `--inverse` | `#181818` | `#FAFAFA` | Khối nổi bật tương phản |

Nguyên tắc:
- Giao diện gần như đơn sắc; indigo chỉ cho điểm cần chú ý. Mỗi màn hình tối đa một nút indigo nổi bật.
- Xanh/đỏ chỉ dùng cho số tiền và trạng thái. Luôn kèm dấu `+`/`−` hoặc icon, không chỉ dựa vào màu.
- Trang giới thiệu và đăng nhập có thể dùng gradient nền rất nhạt (trắng → `#FDF1EA` → `#EEF0FF`).
- Hỗ trợ Sáng / Tối / Theo hệ thống.

### Typography

- Font **Be Vietnam Pro** (hoặc Inter), load bằng `next/font`. Số tiền và bảng dùng `tabular-nums`.
- Tiêu đề `font-semibold`, `tracking-tight`, line-height chặt.
- Kích thước chữ:
  - Hero: `text-5xl md:text-6xl`
  - H1 trong app: `text-2xl`
  - Tiêu đề card: `text-lg`
  - Nội dung: `text-base`
  - Số KPI: `text-4xl font-light`

### Bố cục và component

- App: sidebar trái `w-60` + nội dung `max-w-7xl`. Trên mobile, sidebar thành menu ẩn và có thanh điều hướng dưới.
- Chia nhóm bằng đường kẻ 1px `--border`, không dùng khối nền đậm.
- **Card**: `rounded-2xl`, viền `--border`, bóng rất nhẹ.
- **Nút**:
  - Primary marketing: accent, `rounded-full`.
  - Primary trong app: `--foreground`, `rounded-lg h-10`.
  - Secondary: nền trắng có viền.
  - Link: chữ kèm mũi tên `›`.
- **Input**: `h-10 rounded-lg`, focus ring accent.
- **Bảng giao dịch**: chỉ đường kẻ ngang, số tiền căn phải.
- **Thanh tiến độ ngân sách**: đổi màu accent → warning → expense theo mức dùng.
- **Biểu đồ**: tối giản, chỉ có lưới ngang mảnh. Series chính màu accent; thu/chi dùng `--income`/`--expense`; tránh dải màu cầu vồng.
- **Icon**: lucide `stroke-width 1.5`.
- **Chuyển động**: 150–200ms, tôn trọng `prefers-reduced-motion`.
- **Tiếp cận**: tương phản tối thiểu AA, focus ring luôn nhìn thấy, form có `label` và lỗi hiển thị bằng chữ.
- Thao tác nguy hiểm (xoá ví, xoá mục tiêu…) luôn có hộp thoại xác nhận.
