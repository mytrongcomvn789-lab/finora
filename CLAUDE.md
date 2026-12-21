# CLAUDE.md

Hướng dẫn cho Claude Code khi làm việc trong repo này.

## Tổng quan dự án

**Finora**: website **quản lý tài chính cá nhân**: theo dõi thu/chi, tài khoản, ngân sách, mục tiêu tiết kiệm và báo cáo. Người dùng chính là người Việt, tiền tệ mặc định **VND**.

Tính năng chính (theo thứ tự ưu tiên):
1. Đăng nhập / đăng ký (email + Google)
2. Tài khoản (tiền mặt, ngân hàng, ví điện tử, thẻ tín dụng) và số dư
3. Giao dịch: thu, chi, chuyển khoản giữa các tài khoản; danh mục; ghi chú; tìm kiếm và lọc
4. Ngân sách theo tháng cho từng danh mục, có cảnh báo khi vượt
5. Dashboard: tổng tài sản, dòng tiền tháng, chi tiêu theo danh mục, xu hướng
6. Mục tiêu tiết kiệm
7. Giao dịch định kỳ, nhập/xuất CSV

## Tech stack (đề xuất, đổi ở đây nếu chọn khác)

- **Next.js (App Router) + TypeScript** (strict mode)
- **Tailwind CSS** + **shadcn/ui** (Radix) cho component
- **Prisma** + **PostgreSQL**
- **Auth.js** (NextAuth) cho xác thực
- **Zod** cho validate (dùng chung client/server)
- **Recharts** cho biểu đồ
- **lucide-react** cho icon
- Package manager: **pnpm**

## Lệnh thường dùng

```bash
pnpm install          # cài dependencies
pnpm dev              # chạy dev server (http://localhost:3000)
pnpm build            # build production
pnpm lint             # ESLint
pnpm typecheck        # tsc --noEmit
pnpm test             # Vitest
pnpm prisma migrate dev   # tạo/áp migration
pnpm prisma studio        # xem DB
```

Trước khi báo xong một thay đổi: chạy `pnpm lint`, `pnpm typecheck` và `pnpm test`.

## Cấu trúc thư mục

```
src/
  app/
    (marketing)/        # landing page công khai
    (auth)/             # đăng nhập, đăng ký
    (app)/              # khu vực đã đăng nhập: dashboard, transactions, accounts, budgets, goals, settings
    api/
  components/
    ui/                 # component gốc từ shadcn, đã chỉnh theo design system
    charts/
    <feature>/          # component theo tính năng
  lib/
    money.ts            # mọi xử lý tiền
    date.ts             # mọi xử lý ngày
    validations/        # Zod schemas
  server/               # truy vấn DB, server actions
prisma/schema.prisma
```

## Quy tắc nghiệp vụ (bắt buộc)

- **Tiền lưu dạng số nguyên** (`BigInt`/`Int` theo đơn vị nhỏ nhất; VND không có phần thập phân). Không bao giờ dùng `float` cho tiền. Mọi phép tính và định dạng tiền đi qua `src/lib/money.ts`.
- Mỗi giao dịch thuộc một `userId`. **Mọi truy vấn phải lọc theo user đang đăng nhập**, kể cả update/delete theo id.
- Số dư tài khoản tính từ giao dịch (hoặc cập nhật trong cùng transaction DB); không để hai nguồn lệch nhau.
- Chuyển khoản giữa tài khoản = hai bút toán liên kết, không tính vào thu/chi.
- Ngày giờ lưu UTC, hiển thị theo `Asia/Ho_Chi_Minh`. "Tháng" của ngân sách tính theo giờ Việt Nam.
- Xoá dữ liệu quan trọng (tài khoản, nhiều giao dịch) phải có hộp thoại xác nhận.

## Định dạng hiển thị

- Tiền: `Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })` → `1.250.000 ₫`. Số lớn trên dashboard có thể rút gọn: `1,2 tr`, `3,5 tỷ`.
- Ngày: `21/12/2026`; tương đối khi gần: "Hôm nay", "Hôm qua".
- Giao diện tiếng Việt. Gom chuỗi UI vào một chỗ để sau này dễ thêm tiếng Anh.

---

## Design system

Lấy cảm hứng từ ảnh tham khảo (`design-reference/workos-authkit.png`, chỉ có trên máy, không commit): **tối giản, nền trắng, chữ đậm gần đen, một màu nhấn indigo, nhiều khoảng trắng, đường kẻ mảnh, bóng đổ rất nhẹ**. Cảm giác: gọn gàng, đáng tin, "sản phẩm phần mềm cao cấp", không phải app ngân hàng sặc sỡ. Chỉ lấy phong cách, không sao chép logo, nội dung hay bố cục y hệt của trang đó.

### Màu sắc

Định nghĩa dưới dạng CSS variables trong `globals.css` và map vào Tailwind. Không hard-code mã màu trong component.

| Token | Giá trị | Dùng cho |
|---|---|---|
| `--background` | `#FFFFFF` | Nền trang |
| `--surface` | `#F9F9FB` | Nền section phụ, nền card lồng, sidebar |
| `--foreground` | `#18181B` | Tiêu đề, chữ chính, nút primary đen |
| `--muted-foreground` | `#656B8A` | Mô tả, phụ đề (xám ngả xanh) |
| `--subtle` | `#9CA0B3` | Placeholder, nhãn phụ, trục biểu đồ |
| `--border` | `#E8EAED` | Viền card, đường chia section |
| `--accent` | `#6366F1` | Màu thương hiệu: CTA chính, link, nhãn eyebrow, focus ring |
| `--accent-hover` | `#5558E8` | Hover của accent |
| `--accent-soft` | `#EEF0FF` | Nền badge / highlight nhạt |
| `--income` | `#16A34A` | Số tiền thu |
| `--expense` | `#DC2626` | Số tiền chi, vượt ngân sách |
| `--warning` | `#D97706` | Ngân sách gần chạm ngưỡng (≥ 80%) |
| `--inverse` | `#181818` | Section tối (khối thống kê nổi bật, footer) |

Nguyên tắc:
- Giao diện gần như đơn sắc; **indigo chỉ dùng cho điểm cần chú ý** (CTA, trạng thái active, liên kết). Mỗi màn hình tối đa một nút indigo nổi bật.
- Xanh/đỏ chỉ dùng cho **số tiền và trạng thái**, không làm màu trang trí.
- Không chỉ dựa vào màu để phân biệt thu/chi: luôn kèm dấu `+` / `−` hoặc icon.
- Hero và trang đăng nhập có thể dùng một **gradient rất nhạt** ở nền (trắng → hồng đào nhạt `#FDF1EA` → tím nhạt `#EEF0FF`), độ đậm thấp, không phủ lên nội dung.
- Có dark mode: đảo nền sang `#111113`/`#18181B`, viền `#27272A`, giữ nguyên accent.

### Typography

- Font: **Inter** (hoặc *Be Vietnam Pro* nếu cần dấu tiếng Việt đẹp hơn), load bằng `next/font`. Font số: bật `font-variant-numeric: tabular-nums` cho mọi số tiền và bảng.
- Tiêu đề lớn: `font-semibold`/`font-bold`, **letter-spacing âm** (`tracking-tight`, hero dùng `-0.03em`), line-height chặt (`1.1`).
- Thang chữ:
  - Hero: `text-5xl md:text-6xl`
  - H1 trang trong app: `text-2xl font-semibold`
  - H2 section / tiêu đề card: `text-lg font-semibold`
  - Body: `text-base` (16px), mô tả dùng màu `--muted-foreground`, `leading-relaxed`
  - Eyebrow (nhãn nhỏ phía trên tiêu đề): `text-sm font-medium`, màu accent hoặc muted, có thể kèm icon nét mảnh
  - Số lớn (KPI, tổng tài sản): `text-4xl md:text-5xl font-light` hoặc `font-medium`, tabular-nums

### Bố cục và khoảng cách

- Container: `max-w-6xl` cho marketing, app dùng sidebar trái (`w-60`) + nội dung `max-w-7xl`.
- Section marketing cách nhau rộng (`py-24`), tiêu đề section căn giữa, tối đa 2 dòng.
- Section và các nhóm chia bằng **đường kẻ 1px `--border`**, không dùng nền đổ khối đậm.
- Lưới 4px của Tailwind; padding card `p-5`/`p-6`.
- Mobile-first; ở mobile, sidebar thành menu ẩn (nút tròn viền mảnh như ảnh tham khảo) và thanh điều hướng dưới.

### Component

- **Card**: nền trắng, `border border-[--border]`, `rounded-2xl`, bóng rất nhẹ (`shadow-[0_1px_2px_rgba(16,24,40,0.04),0_8px_24px_rgba(16,24,40,0.06)]`). Card nổi bật (preview, form đăng nhập) có thể đặt trong khung ngoài `bg-[--surface] rounded-3xl p-3`.
- **Nút**:
  - Primary marketing: nền accent, chữ trắng, `rounded-full`, `h-12 px-8`, bóng màu accent nhạt.
  - Primary trong app/form: nền `--foreground` (đen), chữ trắng, `rounded-lg`, `h-10`.
  - Secondary: nền trắng, viền `--border`, chữ `--foreground`.
  - Ghost/link: chữ, kèm mũi tên `›` (`ChevronRight`) như "Read the docs ›".
- **Input**: `h-10`, viền `--border`, `rounded-lg`, placeholder màu `--subtle`, focus ring accent 2px.
- **Danh sách tính năng / checklist**: icon check tròn nền đen, chữ `text-base`.
- **Badge danh mục**: `rounded-full`, nền `--accent-soft` hoặc `--surface`, chữ nhỏ.
- **Bảng giao dịch**: không viền dọc, chỉ đường kẻ ngang mảnh; số tiền căn phải; hover hàng nền `--surface`.
- **Progress bar ngân sách**: cao 6–8px, `rounded-full`, đổi accent → warning → expense theo mức dùng.
- **Section tối**: một khối `bg-[--inverse]` chữ trắng cho số liệu nổi bật (ví dụ "Bạn đã tiết kiệm 23% thu nhập năm nay"), số rất lớn `font-light`, có thể kèm hàng thanh dọc gradient nhạt giống khối uptime trong ảnh.
- Icon: lucide, `stroke-width 1.5`, size 16–20.

### Biểu đồ

- Tối giản: không lưới dọc, lưới ngang mảnh màu `--border`, trục chữ `--subtle` cỡ `text-xs`.
- Series chính màu accent; thu/chi dùng `--income`/`--expense`; danh mục dùng dải indigo/xám/tím nhạt, tránh cầu vồng.
- Tooltip là card trắng nhỏ, viền mảnh, số định dạng VND.

### Chuyển động

- Nhẹ và ngắn: `transition` 150–200ms cho hover/focus; fade + dịch 8px khi xuất hiện.
- Tôn trọng `prefers-reduced-motion`.

### Khả năng tiếp cận

- Tương phản chữ tối thiểu AA (chữ muted `#656B8A` trên trắng đạt AA; không dùng `--subtle` cho đoạn văn).
- Mọi phần tử tương tác có focus ring nhìn thấy được, dùng được bằng bàn phím.
- Form có `label`, lỗi hiển thị bằng chữ cạnh trường.

---

## Quy ước code

- TypeScript strict, không dùng `any`. Kiểu dữ liệu suy ra từ Prisma/Zod khi có thể.
- Mặc định Server Components; chỉ thêm `"use client"` khi cần state/tương tác.
- Thay đổi dữ liệu qua Server Actions, input luôn validate bằng Zod ở server.
- Component đặt tên PascalCase, file kebab-case (`transaction-table.tsx`).
- Class Tailwind gộp bằng `cn()`; biến thể component dùng `cva`.
- Không thêm thư viện mới nếu chưa cần; hỏi trước khi thêm dependency lớn.
- Không commit `.env`; biến môi trường mẫu để trong `.env.example`.
- Test (Vitest) bắt buộc cho `lib/money.ts`, `lib/date.ts` và logic tính số dư/ngân sách.
