# Finora: Hướng dẫn giao diện

> Nguồn: `docs/PRD.md` §22–24, Phụ lục A21; phiên bản trước của `.claude/rules/design-system.md`.
> `.claude/rules/design-system.md` giữ bản tóm tắt quy tắc bắt buộc; tài liệu này là bản đầy đủ.
> Các giả định trong tài liệu này đã được product owner duyệt ngày 22/12/2026 (PRD Phụ lục A, A30–A39).

---

## 1. Nguyên tắc

1. **Tối giản, gần như đơn sắc.** Nền trắng, chữ đậm gần đen, đường kẻ mảnh, bóng rất nhẹ, nhiều khoảng trắng. Lấy phong cách từ ảnh tham khảo (`design-reference/`, chỉ có trên máy); không sao chép logo, nội dung hay bố cục.
2. **Một màu nhấn indigo** cho điểm cần chú ý: CTA, link, trạng thái active, focus ring. Tối đa một nút indigo nổi bật mỗi màn hình.
3. **Màu có nghĩa.** Xanh lá = thu/tích cực, đỏ = chi/vượt, hổ phách = cảnh báo. Chỉ dùng cho số tiền và trạng thái, và **luôn kèm** dấu `+`/`−` hoặc icon.
4. **Số liệu là trung tâm.** Số tiền dễ đọc, căn phải trong bảng, `tabular-nums`.
5. **Không hard-code màu** trong component; mọi màu qua CSS variable.
6. **Chuyển động tiết chế**, tôn trọng `prefers-reduced-motion`.
7. **Tiếp cận là yêu cầu**, không phải tuỳ chọn: tương phản AA, bàn phím dùng được, form có nhãn.

---

## 2. Design token

Khai báo trong `src/app/globals.css` (`:root` cho sáng, `.dark` cho tối), map sang Tailwind 4 bằng `@theme inline` trong cùng file (`--color-background: var(--background)`...), không có `tailwind.config.ts`. Chế độ tối bật bằng class `.dark` trên `<html>` (`next-themes`, `attribute="class"`).

### 2.1. Màu

| Token | Sáng | Tối | Dùng cho |
|---|---|---|---|
| `--background` | `#FFFFFF` | `#111113` | Nền trang |
| `--surface` | `#F9F9FB` | `#18181B` | Nền phụ, sidebar, nền hàng hover, khối nhóm |
| `--card` | `#FFFFFF` | `#18181B` | Card, popover, dialog |
| `--foreground` | `#18181B` | `#F4F4F5` | Chữ chính; nền nút primary trong app |
| `--foreground-inverse` | `#FFFFFF` | `#18181B` | Chữ trên nút primary |
| `--muted-foreground` | `#656B8A` | `#A1A1AA` | Mô tả, phụ đề, nhãn |
| `--subtle` | `#9CA0B3` | `#71717A` | Placeholder, trục biểu đồ, icon phụ (không dùng cho chữ quan trọng) |
| `--border` | `#E8EAED` | `#27272A` | Viền, đường chia |
| `--input` | `#E8EAED` | `#3F3F46` | Viền ô nhập |
| `--accent` | `#6366F1` | `#6366F1` | Màu chủ đạo: trạng thái active, thanh tiến độ, điểm nhấn (không đặt chữ trắng nhỏ lên trên) |
| `--accent-solid` | `#5558E8` | `#5558E8` | Nền nút CTA có chữ trắng (5,3:1) |
| `--accent-hover` | `#4F46E5` | `#4F46E5` | Hover của nút CTA (6,3:1) |
| `--accent-text` | `#4F46E5` | `#A5B4FC` | Chữ link, chữ màu nhấn (đạt AA) |
| `--accent-soft` | `#EEF0FF` | `#1E1B4B` | Nền badge, mục active trong sidebar |
| `--income` | `#15803D` | `#22C55E` | Chữ số tiền thu |
| `--income-soft` | `#DCFCE7` | `#052E16` | Nền badge thu |
| `--expense` | `#DC2626` | `#EF4444` | Chữ số tiền chi, vượt ngân sách, lỗi |
| `--expense-soft` | `#FEE2E2` | `#450A0A` | Nền badge chi, nền thông báo lỗi |
| `--expense-on-soft` | `#B91C1C` | `#F87171` | Chữ trên nền `--expense-soft` |
| `--expense-solid` | `#DC2626` | `#DC2626` | Nền nút `destructive` có chữ trắng (4,8:1) |
| `--warning` | `#B45309` | `#F59E0B` | Chữ cảnh báo, ngân sách gần hết |
| `--warning-soft` | `#FEF3C7` | `#451A03` | Nền cảnh báo |
| `--inverse` | `#181818` | `#FAFAFA` | Khối nổi bật tương phản (banner marketing) |
| `--ring` | `#6366F1` | `#818CF8` | Focus ring |

Điều chỉnh so với bản tóm tắt cũ:

- Thêm `--card` trắng theo PRD §24 ("bề mặt (card): trắng"); `--surface` chỉ còn cho nền phụ.
- `--income` sáng đổi `#16A34A` → `#15803D` và `--warning` sáng đổi `#D97706` → `#B45309`, vì màu cũ chỉ đạt khoảng 3,2:1 trên nền trắng, không đủ AA cho chữ thường.
- Thêm `--accent-text`: indigo `#6366F1` trên nền trắng chỉ khoảng 4,4:1, dưới mức AA cho chữ nhỏ.
- Thêm `--accent-solid`, `--expense-solid`, `--expense-on-soft` và đổi `--accent-hover`: chữ trắng trên `#6366F1` chỉ 4,47:1, trên `#818CF8` 2,98:1; chữ `#DC2626` trên `#FEE2E2` 3,95:1.
- Thanh tiến độ và các mảng màu lớn (không phải chữ) vẫn có thể dùng `#16A34A`/`#D97706` qua token `--chart-*` ở §6.

Gradient nền chỉ cho trang giới thiệu và trang xác thực: `linear-gradient(180deg, #FFFFFF 0%, #FDF1EA 55%, #EEF0FF 100%)`; tối: `#111113 → #1E1B4B` rất nhạt.

### 2.2. Bo góc

| Token | Giá trị | Dùng cho |
|---|---|---|
| `rounded-lg` | 8px | Input, nút trong app, badge vuông |
| `rounded-xl` | 12px | Dropdown, popover, toast |
| `rounded-2xl` | 16px | Card, dialog |
| `rounded-full` | | Nút marketing, avatar, chip lọc, badge tròn |

### 2.3. Bóng

| Token | Giá trị (sáng) | Dùng cho |
|---|---|---|
| `shadow-card` | `0 1px 2px rgb(16 24 40 / 0.04)` | Card |
| `shadow-popover` | `0 8px 24px rgb(16 24 40 / 0.08)` | Dropdown, popover, dialog |

Chế độ tối không dùng bóng; phân tách bằng viền `--border`.

---

## 3. Typography

- Font **Be Vietnam Pro** qua `next/font/google`, subset `vietnamese` và `latin`, các độ đậm 300/400/500/600. Biến `--font-sans`.
- Số tiền, bảng, KPI: `tabular-nums`.
- Tiêu đề: `font-semibold tracking-tight`, line-height chặt (`leading-tight`).

| Vai trò | Class |
|---|---|
| Hero (marketing) | `text-5xl md:text-6xl font-semibold tracking-tight` |
| H1 trang trong app | `text-2xl font-semibold tracking-tight` |
| H2 khu vực | `text-lg font-semibold` |
| Tiêu đề card | `text-lg font-medium` |
| Nội dung | `text-base` (giữ 16px cả trên điện thoại để iOS không tự phóng to khi chạm ô nhập) |
| Phụ, nhãn | `text-sm text-muted-foreground` |
| Chú thích | `text-xs text-muted-foreground` |
| Số KPI | `text-4xl font-light tabular-nums` (mobile `text-3xl`) |
| Số tiền trong bảng | `text-sm font-medium tabular-nums` |

---

## 4. Khoảng cách và bố cục

- Thang khoảng cách Tailwind gốc 4px. Dùng chủ yếu: `2` (8px), `3` (12px), `4` (16px), `6` (24px), `8` (32px), `12` (48px).
- Padding card: `p-6` (mobile `p-4`). Khoảng cách giữa các card: `gap-6` (mobile `gap-4`).
- Nội dung trang: `max-w-7xl mx-auto px-4 md:px-8 py-6 md:py-8`.
- Chia nhóm bằng đường kẻ 1px `--border`, không dùng khối nền đậm.

### 4.1. Breakpoint

| Tên | Từ | Bố cục |
|---|---|---|
| mặc định | 0 | Điện thoại: một cột, thanh điều hướng dưới, sidebar ẩn trong menu |
| `md` | 768px | Máy tính bảng: hai cột cho lưới KPI và biểu đồ; vẫn dùng menu ẩn |
| `lg` | 1024px | Máy tính: sidebar cố định `w-60`, không có thanh điều hướng dưới |

### 4.2. Khung ứng dụng (`AppShell`)

- **Sidebar** (`lg` trở lên): logo, 9 mục theo PRD §22 (Tổng quan, Giao dịch, Ví, Ngân sách, Mục tiêu tiết kiệm, Giao dịch định kỳ, Báo cáo, Thông báo, Cài đặt), mục "Danh mục" nằm dưới Cài đặt dưới dạng liên kết phụ, cuối sidebar là avatar + tên + menu (Hồ sơ, Đăng xuất). Mục active: nền `--accent-soft`, chữ `--accent-text`.
- **Topbar**: tiêu đề trang (mobile), chuông thông báo kèm số chưa đọc, nút "Thêm giao dịch".
- **Thanh điều hướng dưới** (dưới `lg`): Tổng quan, Giao dịch, nút tròn `+` ở giữa (thêm giao dịch), Ngân sách, Menu (mở sheet chứa các mục còn lại). Cao 64px cộng `env(safe-area-inset-bottom)`.

---

## 5. Component nền

Lấy từ shadcn/ui, chỉnh theo token. Biến thể bằng `cva`, gộp class bằng `cn()`.

### 5.1. Nút (`Button`)

| Biến thể | Kiểu | Dùng cho |
|---|---|---|
| `primary` | nền `--foreground`, chữ `--foreground-inverse`, `rounded-lg h-10 px-4` | Hành động chính trong app |
| `accent` | nền `--accent-solid`, hover `--accent-hover`, chữ trắng, `rounded-lg` (trong app) hoặc `rounded-full` (marketing) | CTA nổi bật nhất màn hình (tối đa một) |
| `secondary` | nền `--card`, viền `--border`, chữ `--foreground` | Hành động phụ |
| `ghost` | trong suốt, hover `--surface` | Nút icon, thao tác trong bảng |
| `destructive` | nền `--expense-solid`, chữ trắng | Xác nhận xoá trong dialog |
| `link` | chữ `--accent-text`, kèm `›` | Liên kết "Xem tất cả ›" |

Kích thước: `sm` `h-8`, mặc định `h-10`, `lg` `h-12`. Nút đang xử lý: spinner + vô hiệu hoá, giữ nguyên độ rộng.

### 5.2. Ô nhập

- `Input`, `Select`, `Textarea`: `h-10 rounded-lg`, viền `--input`, nền `--card`, focus `ring-2 ring-[--ring] ring-offset-2`.
- `MoneyInput`: bàn phím số (`inputMode="numeric"`), hiển thị nhóm nghìn theo tuỳ chọn khi gõ, hậu tố `₫`, giá trị gửi đi là chuỗi số nguyên. Không cho nhập phần thập phân. Ô nhận số âm (số dư đầu kỳ, điều chỉnh số dư) có nút `±` bên trái vì bàn phím số không có dấu trừ. Dán số không đọc chắc được (`12.5`) thì giữ giá trị cũ và báo bằng toast.
- `DatePicker`: popover lịch tuần bắt đầu thứ Hai, tiếng Việt; hiển thị theo `dateFormat` của người dùng.
- Nhãn luôn hiển thị phía trên ô (không chỉ dùng placeholder). Lỗi hiển thị bằng chữ `text-sm text-[--expense]` dưới ô, kèm `aria-describedby`.

### 5.3. Card

`rounded-2xl border border-[--border] bg-[--card] shadow-card`. Tiêu đề card `text-lg font-medium`, hành động phụ ở góc phải dạng `link`.

### 5.4. Bảng

- Chỉ đường kẻ ngang `--border`; header `text-xs uppercase tracking-wide text-muted-foreground`.
- Số tiền căn phải; hàng cao 56px; hover `--surface`.
- Dưới `md`, bảng giao dịch đổi thành danh sách dạng thẻ: icon danh mục, tên, ví · ngày, số tiền bên phải.

### 5.5. Badge

`rounded-full px-2.5 py-0.5 text-xs font-medium`. Biến thể: `neutral` (`--surface`), `accent` (`--accent-soft`), `income`, `expense`, `warning` (nền `-soft`, chữ màu đậm tương ứng; `expense` dùng `--expense-on-soft`).

### 5.6. Dialog, Sheet, Toast

- `Dialog`: `rounded-2xl`, tối đa `max-w-lg`; trên mobile trượt lên từ cạnh dưới (cùng component). Hàng nút dính ở đáy khi nội dung phải cuộn. Bấm ra ngoài không đóng, để không mất dữ liệu đang nhập.
- `ConfirmDialog` cho mọi thao tác nguy hiểm (xoá ví, xoá danh mục, xoá mục tiêu, xoá ngân sách, xoá quy tắc định kỳ): tiêu đề nêu rõ đối tượng, mô tả hậu quả, nút `destructive` "Xoá" và `secondary` "Huỷ". Xoá giao dịch **không** cần dialog vì có hoàn tác.
- `Toast` (sonner): góc dưới phải (mobile: trên thanh điều hướng dưới), tự đóng sau 4 giây; toast "Đã xoá giao dịch" có nút "Hoàn tác" và tồn tại 10 giây (A7).

### 5.7. Thanh tiến độ

- Ngân sách: cao 8px, `rounded-full`, nền `--border` (`--surface` trùng màu thẻ ở chế độ tối). Màu theo `level`: `NORMAL` → `--accent`, `NEAR_LIMIT` → `--chart-warning`, `EXCEEDED` → `--expense`. Luôn kèm nhãn chữ "Đã dùng 85%" và icon cảnh báo khi không bình thường.
- Mục tiêu: cùng kiểu, màu `--accent`; đạt 100% hiển thị badge "Hoàn thành".

### 5.8. Icon

lucide-react, `stroke-width={1.5}`, cỡ 16px trong chữ, 20px trong nút, 24px trong sidebar. Icon chỉ mang tính trang trí có `aria-hidden`; nút chỉ có icon phải có `aria-label`.

### 5.9. Chuyển động

150–200ms, `ease-out`, chỉ cho hover, mở/đóng popover, dialog, sheet. Trong `@media (prefers-reduced-motion: reduce)` tắt transform, giữ fade ngắn.

---

## 6. Biểu đồ

### 6.1. Nguyên tắc

- Recharts, bọc trong `components/charts/` để thống nhất kiểu.
- Tối giản: chỉ lưới ngang mảnh (`stroke: --border`, `strokeDasharray` không dùng), không viền khung, trục `--subtle` cỡ `text-xs`.
- Trục tiền rút gọn (`1,2 tr`, `3,5 tỷ`); tooltip hiển thị đầy đủ `1.250.000 ₫`.
- Không dùng dải màu cầu vồng. Series chính màu accent; thu/chi dùng màu thu/chi.
- Dữ liệu đã tổng hợp ở backend; frontend không cộng dồn giao dịch.
- Mỗi biểu đồ có tiêu đề, và có số liệu dạng chữ: mục "Xem bảng số liệu" mở ra được (`ChartTable`), hoặc danh sách kèm số tiền bên cạnh.

### 6.2. Token biểu đồ

| Token | Sáng | Tối |
|---|---|---|
| `--chart-primary` | `#6366F1` | `#818CF8` |
| `--chart-income` | `#15803D` | `#22C55E` |
| `--chart-expense` | `#F87171` | `#DC2626` |
| `--chart-warning` | `#D97706` | `#F59E0B` |
| `--chart-muted` | `#C7CAD6` | `#3F3F46` |

Màu thu và chi trong biểu đồ chênh rõ về độ sáng để người mù màu đỏ – xanh vẫn phân biệt được, nên khác đôi chút với `--income`/`--expense` của chữ.

### 6.3. Màu danh mục

Biểu đồ theo danh mục dùng màu của chính danh mục (người dùng chọn từ bảng sau). Nhiều hơn 6 danh mục thì gộp phần còn lại thành "Khác" màu `--chart-muted`.

`#F97316`, `#0EA5E9`, `#EC4899`, `#8B5CF6`, `#14B8A6`, `#EAB308`, `#EF4444`, `#6366F1`, `#D946EF`, `#16A34A`, `#F59E0B`, `#71717A`.

### 6.4. Các loại biểu đồ

| Biểu đồ | Kiểu | Ghi chú |
|---|---|---|
| Thu và chi theo thời gian | Cột nhóm (thu/chi) | Bucket ngày hoặc tháng theo `bucketUnit` |
| Chi tiêu theo danh mục | Donut + danh sách xếp hạng bên cạnh | Giữa donut là tổng chi |
| Xu hướng chi tiêu theo tháng | Đường, một series accent | 6 tháng |
| Tiến độ ngân sách | Danh sách thanh tiến độ (§5.7) | Không dùng biểu đồ tròn |
| Dòng tiền | Cột ròng (dương xanh, âm đỏ) + đường luỹ kế accent | |
| Biến động số dư ví | Area một màu accent, độ mờ 10% | |

---

## 7. Trạng thái

Mọi màn hình có đủ bốn trạng thái (PRD §18, `frontend.md`).

| Trạng thái | Cách thể hiện |
|---|---|
| Đang tải | `Skeleton` giữ đúng hình dạng nội dung (card KPI, hàng bảng, khung biểu đồ); không dùng spinner toàn trang. Nút đang gửi có spinner riêng |
| Trống | `EmptyState`: icon lucide 40px `--subtle`, tiêu đề ngắn, một câu giải thích, một nút hành động. Ví dụ: "Chưa có giao dịch nào. Ghi lại khoản thu hoặc chi đầu tiên." + "Thêm giao dịch" |
| Lỗi | `ErrorState` trong vùng bị lỗi (không làm trắng cả trang): thông điệp tiếng Việt theo `code` của `ProblemDetail`, nút "Thử lại". Lỗi form hiển thị dưới từng ô theo `errors[].field`, lỗi chung ở đầu form |
| Thành công | Toast ngắn ("Đã lưu giao dịch"); dữ liệu liên quan tự làm mới |

Cảnh báo nghiệp vụ:

- Ví âm: badge `expense` "Số dư âm" trên thẻ ví và dòng cảnh báo trên Dashboard (§8.6 PRD).
- Ngân sách gần hết/vượt: badge `warning`/`expense` + icon.
- Không có mạng: `OfflineBanner`, banner mỏng đầu trang "Mất kết nối mạng, đang chờ kết nối lại". Mọi request tạm dừng và tự gửi tiếp khi có mạng.
- Địa chỉ không có: `not-found.tsx`. Code giao diện bị lỗi: `error.tsx` (`CrashPage`), trong ứng dụng vẫn giữ thanh điều hướng.

---

## 8. Định dạng hiển thị

Toàn bộ định dạng nằm trong `lib/money.ts` và `lib/date.ts`, đọc tuỳ chọn người dùng từ `GET /settings`.

| Loại | `DOT_GROUPING` / `DD_MM_YYYY` (mặc định) | `COMMA_GROUPING` / `YYYY_MM_DD` |
|---|---|---|
| Tiền | `1.250.000 ₫` | `1,250,000 ₫` |
| Tiền rút gọn | `1,2 tr`, `3,5 tỷ` | `1.2 tr`, `3.5 tỷ` |
| Ngày | `21/12/2026` | `2026-12-21` |

- Dấu: thu `+1.250.000 ₫` màu `--income` kèm icon `arrow-down-left`; chi `−85.000 ₫` màu `--expense` kèm `arrow-up-right`; chuyển tiền màu `--foreground` kèm `arrow-left-right`, dấu theo ngữ cảnh ví (trong chi tiết ví: ra là `−`, vào là `+`; trong danh sách chung không có dấu); điều chỉnh kèm icon `scale`, dấu theo số tiền. Dấu trừ dùng ký tự `−` (U+2212).
- Ngày gần: "Hôm nay", "Hôm qua"; còn lại theo định dạng trên. "Hôm nay" tính theo giờ `Asia/Ho_Chi_Minh`.
- Ngôn ngữ, tiền tệ, múi giờ cố định trong MVP.

---

## 9. Khả năng tiếp cận

- Tương phản tối thiểu AA: chữ thường 4,5:1, chữ lớn và thành phần đồ hoạ 3:1. Token ở §2.1 đã chọn để đạt mức này.
- Focus ring luôn nhìn thấy (`focus-visible`), không bao giờ `outline: none` mà không thay thế.
- Mọi thao tác làm được bằng bàn phím; dialog bẫy focus và trả focus khi đóng; `Esc` đóng popover/dialog.
- Form: `label` gắn với ô, lỗi bằng chữ, `aria-invalid`, `aria-describedby`; thông báo lỗi chung trong vùng `role="alert"`.
- Không chỉ dùng màu để phân biệt thu/chi, mức ngân sách, trạng thái.
- Vùng chạm tối thiểu 44×44px trên mobile.
- `lang="vi"` trên `<html>`. Số đếm thông báo có `aria-label` ("3 thông báo chưa đọc").
- Biểu đồ có tóm tắt chữ (§6.1).
- Khối giữ chỗ khi tải không có chữ, nên `LoadingStatus` báo "Đang tải dữ liệu" cho trình đọc màn hình.
- `tests/e2e/accessibility.spec.ts` quét mọi trang bằng axe ở cả hai chế độ màu, trên máy tính và điện thoại. Thêm trang mới thì thêm đường dẫn vào đó.

---

## 10. Danh sách màn hình

Đường dẫn theo `ARCHITECTURE.md` §3.

### 10.1. Trang công khai

| Màn hình | Đường dẫn | Bố cục và thành phần |
|---|---|---|
| Giới thiệu | `/` | Nền gradient nhạt; header (logo, "Đăng nhập", nút accent `rounded-full` "Bắt đầu miễn phí"); hero chữ lớn, nút tối `rounded-full` "Tạo tài khoản" + ảnh chụp giao diện Dashboard; 4 khối tính năng (ví, giao dịch, ngân sách, tiết kiệm) dạng lưới; footer mảnh có nút đổi giao diện. Ảnh nằm ở `src/assets/landing/`, chụp trang Tổng quan với dữ liệu mẫu, riêng cho sáng/tối và máy tính/điện thoại; Tổng quan đổi nhiều thì chụp lại |
| Đăng nhập | `/login` | Card giữa trang `max-w-sm` trên nền gradient; logo, tiêu đề, email, mật khẩu (nút hiện/ẩn), nút primary toàn chiều rộng, liên kết "Quên mật khẩu?" và "Tạo tài khoản". Lỗi `INVALID_CREDENTIALS` hiển thị ở đầu form |
| Đăng ký | `/register` | Như đăng nhập: họ tên, email, mật khẩu, xác nhận mật khẩu; gợi ý "Tối thiểu 8 ký tự" |
| Quên mật khẩu | `/forgot-password` | Ô email; sau khi gửi luôn hiển thị cùng một thông điệp "Nếu email tồn tại, chúng tôi đã gửi liên kết…" |
| Đặt lại mật khẩu | `/reset-password?token=` | Mật khẩu mới, xác nhận; thành công chuyển về đăng nhập kèm thông báo ở đầu form; token lỗi hiển thị trạng thái lỗi + liên kết gửi lại |

### 10.2. Trang cần đăng nhập

| Màn hình | Đường dẫn | Bố cục và thành phần |
|---|---|---|
| Tổng quan | `/dashboard` | `PageHeader` + `DateRangeFilter` (Hôm nay, Tuần này, Tháng này, Tháng trước, Tuỳ chọn); hàng 4 `KpiCard` (Tổng số dư, Tổng thu nhập, Tổng chi tiêu, Dòng tiền ròng); cảnh báo ví âm nếu có; lưới 2 cột: biểu đồ thu/chi theo thời gian (rộng 2/3) + donut chi theo danh mục (1/3); hàng dưới: xu hướng chi 6 tháng + tiến độ ngân sách; card "Giao dịch gần đây" (5 dòng, "Xem tất cả ›") |
| Danh sách giao dịch | `/transactions` | Nút "Thêm giao dịch" dùng chung ở topbar (điện thoại: nút `+` ở thanh dưới), không lặp lại trong trang; thanh lọc: ô tìm kiếm, khoảng ngày, ví, danh mục, khoảng tiền (popover "Khoảng tiền"), loại (chip), ô chọn sắp xếp; bộ lọc phản ánh lên URL; `TransactionTable` phân trang; mỗi dòng có menu Sửa/Xoá; xoá → toast hoàn tác 10 giây |
| Form giao dịch | `/transactions/new`, `/transactions/[id]/edit` | Trên `lg` là trang riêng hai cột (form + xem trước ảnh hưởng số dư); dưới `lg` vẫn là trang đó, xếp một cột, xem trước số dư nằm dưới form. Bộ chọn loại dạng segmented (Chi / Thu / Chuyển tiền); số tiền lớn ở đầu; ví (và ví đích khi chuyển tiền); danh mục dạng lưới icon lọc theo loại; ngày (mặc định hôm nay); tên; ghi chú. Ví/danh mục lưu trữ không có trong danh sách chọn, trừ khi đang là giá trị hiện tại. Chuyển tiền vào/ra ví tiết kiệm hiển thị ghi chú "Sẽ ghi nhận là góp/rút cho mục tiêu …". Giao dịch `ADJUSTMENT` mở form rút gọn (số tiền, ngày, tên, ghi chú) |
| Danh sách ví | `/wallets` | Header + "Thêm ví"; card tổng số dư; lưới `WalletCard` (icon loại, tên, số dư, badge "Số dư âm"/"Tiết kiệm"); tab Đang hoạt động / Đã lưu trữ; dialog tạo/sửa ví |
| Chi tiết ví | `/wallets/[id]` | Header: tên, loại, số dư lớn, menu (Sửa, Điều chỉnh số dư, Lưu trữ/Khôi phục, Xoá); nếu ví gắn mục tiêu thì liên kết tới mục tiêu; biểu đồ biến động số dư 30 ngày; bảng giao dịch của ví (`walletId`). Dialog "Điều chỉnh số dư": nhập số dư thực tế, hiển thị chênh lệch trước khi lưu. Xoá bị chặn → dialog giải thích và đề xuất lưu trữ |
| Quản lý danh mục | `/categories` | Tab Chi tiêu / Thu nhập; danh sách dạng lưới: icon tròn màu danh mục, tên, badge "Mặc định"/"Hệ thống"; menu Sửa, Lưu trữ, Xoá (ẩn với danh mục "Khác"); dialog tạo/sửa với bộ chọn icon và bộ chọn màu (bảng §6.3); mục "Đã lưu trữ" thu gọn ở cuối |
| Quản lý ngân sách | `/budgets`, `/budgets/[id]` | Danh sách `BudgetCard`: tên, danh mục (hoặc "Tổng chi tiêu"), kỳ hiện tại, đã chi / ngân sách, thanh tiến độ, còn lại; dialog tạo/sửa; trang chi tiết có biểu đồ cột các kỳ trước và bảng giao dịch chi thuộc kỳ đang xem |
| Mục tiêu tiết kiệm | `/goals`, `/goals/[id]` | Lưới `GoalCard`: tên, tiến độ %, hiện có / mục tiêu, ngày mục tiêu, trạng thái; trang chi tiết: tiến độ lớn, nút "Góp tiền" (accent) và "Rút tiền" (secondary), thông tin ví tiết kiệm, lịch sử góp/rút phân trang, menu Sửa, Đánh dấu hoàn thành, Mở lại (khi đã hoàn thành hoặc đã huỷ), Huỷ, Xoá. Mục tiêu đã hoàn thành rồi rút tiền vẫn giữ badge "Hoàn thành". Dialog góp/rút: ví nguồn/đích, số tiền, ngày, ghi chú |
| Giao dịch định kỳ | `/recurring`, `/recurring/[id]` | Khối "Chờ xác nhận" ở đầu nếu có (mỗi kỳ: tên, ngày, số tiền có thể sửa, nút Xác nhận / Bỏ qua, hạn chót); danh sách quy tắc: tên, loại, số tiền, tần suất, chế độ, lần tiếp theo, trạng thái, menu Bỏ qua kỳ tới (ghi rõ ngày, vì không lấy lại được)/Tạm dừng/Tiếp tục/Sửa/Xoá; quy tắc đã kết thúc nằm trong mục thu gọn; trang chi tiết có lịch sử thực hiện với badge trạng thái và lý do lỗi |
| Báo cáo | `/reports` | Tab: Thu chi, Danh mục, Dòng tiền, Theo ví, (Tháng/Năm là lựa chọn nhanh của khoảng thời gian); thanh lọc chung (khoảng thời gian, ví, danh mục, loại) phản ánh lên URL, mỗi tab chỉ hiện bộ lọc có tác dụng với nó (Danh mục: không lọc danh mục, loại luôn là thu hoặc chi; Theo ví: chỉ thời gian và một ví, mặc định là ví mặc định); mỗi tab: KPI tóm tắt, biểu đồ, bảng chi tiết (bảng Thu chi và Dòng tiền bỏ các kỳ không có thu chi); nút "Xuất file" (menu Excel / PDF) dùng đúng bộ lọc đang xem |
| Thông báo | `/notifications` | Tab Tất cả / Chưa đọc; danh sách: icon theo loại, tiêu đề, nội dung, thời gian tương đối, chấm chưa đọc; bấm → đánh dấu đã đọc và mở `link`; nút "Đánh dấu tất cả đã đọc" |
| Hồ sơ | `/profile` | Card ảnh đại diện (avatar hoặc chữ cái đầu, nút đổi ảnh, gợi ý định dạng/dung lượng); card thông tin (họ tên, email chỉ đọc); card đổi mật khẩu |
| Cài đặt | `/settings` | Nhóm theo khối có đường kẻ: Giao diện (Sáng/Tối/Theo hệ thống dạng segmented), Định dạng (ngày, số, xem trước), Giao dịch (ví mặc định), Thông báo (công tắc theo nhóm Ngân sách, Mục tiêu, Định kỳ; nhóm Tài khoản luôn bật, hiển thị mờ), Thông tin chỉ đọc (Tiền tệ VND, Ngôn ngữ Tiếng Việt, Múi giờ, ngưỡng ngân sách 80%/100%); liên kết "Quản lý danh mục ›" |

---

## 11. Component dùng chung cần xây dựng

| Component | Vị trí | Mô tả |
|---|---|---|
| `AppShell`, `Sidebar`, `Topbar`, `BottomNav`, `MobileMenuSheet` | `components/layout/` | Khung ứng dụng §4.2 |
| `PageHeader` | `components/layout/` | Tiêu đề, mô tả, khu hành động bên phải |
| `ThemeProvider`, `ThemeToggle` | `components/common/` | `next-themes`. `ThemeSync` áp dụng `settings.theme` trong app; `ThemeToggle` ở trang công khai chỉ đổi trên trình duyệt đó |
| `SegmentedControl`, `Avatar`, `Toaster` | `components/common/` | Nhóm nút chọn một; chữ cái đầu tên (ảnh khi có R2); toast §5.6 |
| `UserMenu` | `components/layout/` | Menu tài khoản cuối sidebar §4.2 |
| `Money` | `components/common/` | Hiển thị tiền: dấu, màu, icon, rút gọn tuỳ chọn, `tabular-nums` |
| `MoneyInput` | `components/common/` | §5.2 |
| `DateLabel`, `DatePicker`, `DateRangeFilter` | `components/common/` | §5.2, §8 |
| `KpiCard` | `components/common/` | Nhãn, số lớn, chú thích nhỏ |
| `EmptyState`, `ErrorState`, `SkeletonBlock` | `components/common/` | §7 |
| `ConfirmDialog` | `components/common/` | §5.6. Backend từ chối thì giải thích trong dialog và đề xuất việc thay thế (lưu trữ) |
| `ActionMenu` | `components/common/` | Nút ba chấm mở danh sách thao tác |
| `UndoToast` | `components/common/` | Toast hoàn tác 10 giây |
| `ProgressBar` | `components/common/` | Thanh tiến độ ngân sách/mục tiêu §5.7 |
| `StatusBadge` | `components/common/` | Badge theo trạng thái/loại |
| `CategoryIcon`, `IconPicker`, `ColorPicker` | `components/categories/` | Icon tròn màu; bộ chọn icon từ danh sách cho phép; bộ chọn màu từ bảng §6.3 |
| `WalletSelect`, `CategorySelect` | `components/common/` | Chỉ hiện mục `ACTIVE` (trừ giá trị hiện tại) |
| `TransactionTable`, `TransactionRow`, `TransactionForm`, `TransactionFilters` | `components/transactions/` | |
| `WalletCard`, `AdjustBalanceDialog` | `components/wallets/` | |
| `BudgetCard`, `BudgetForm` | `components/budgets/` | |
| `GoalCard`, `ContributionDialog` | `components/goals/` | |
| `RecurringRuleRow`, `PendingExecutionCard`, `RecurringFormDialog` | `components/recurring/` | |
| `ChartCard`, `IncomeExpenseChart`, `CategoryDonut`, `TrendLineChart`, `CashFlowChart`, `BalanceAreaChart`, `ChartTooltip` | `components/charts/` | §6 |
| `NotificationBell`, `NotificationItem` | `components/notifications/` | |
| `Pagination` | `components/common/` | Dùng `PageResponse` |
| `FormField` | `components/common/` | Bọc nhãn + ô + lỗi cho React Hook Form |

Danh sách icon cho phép chọn ở danh mục (khoảng 40 icon lucide) nằm trong `components/categories/icon-options.ts` và phải gồm các icon của danh mục mặc định (`DATABASE.md` §8). Backend kiểm tra cùng danh sách (`CategoryIcons.java`):

`utensils`, `coffee`, `beer`, `shopping-cart`, `shopping-bag`, `shirt`, `car`, `bus`, `bike`, `fuel`, `plane`, `house`, `bed`, `lamp`, `receipt`, `zap`, `droplets`, `wifi`, `smartphone`, `tv`, `gamepad-2`, `clapperboard`, `music`, `book-open`, `graduation-cap`, `baby`, `paw-print`, `heart-pulse`, `pill`, `dumbbell`, `sparkles`, `scissors`, `gift`, `heart-handshake`, `wallet`, `banknote`, `piggy-bank`, `landmark`, `trending-up`, `briefcase`, `laptop`, `store`, `wrench`, `circle-ellipsis`.

---

## 12. Điểm đã duyệt (22/12/2026)

1. Đổi `--income` và `--warning` chế độ sáng sang màu đậm hơn, thêm `--card` và `--accent-text` (§2.1).
2. Mục "Danh mục" là liên kết phụ, không phải mục chính của sidebar (PRD §22 không liệt kê).
3. Thanh điều hướng dưới trên điện thoại gồm 4 mục + nút thêm giao dịch.
4. Xoá giao dịch không cần hộp thoại xác nhận vì đã có hoàn tác.
5. Font Be Vietnam Pro (không dùng Inter).
