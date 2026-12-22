---
paths:
  - "frontend/**"
  - "docs/UI_GUIDELINES.md"
---

# Design system

Chi tiết đầy đủ sẽ nằm trong `docs/UI_GUIDELINES.md`; phần dưới là tóm tắt bắt buộc.

Lấy cảm hứng từ ảnh tham khảo (`design-reference/workos-authkit.png`, chỉ có trên máy): **tối giản, nền trắng, chữ đậm gần đen, một màu nhấn indigo, nhiều khoảng trắng, đường kẻ mảnh, bóng đổ rất nhẹ**. Chỉ lấy phong cách, không sao chép logo, nội dung hay bố cục của trang đó.

## Màu sắc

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

## Typography

- Font **Be Vietnam Pro** (hoặc Inter), load bằng `next/font`. Số tiền và bảng dùng `tabular-nums`.
- Tiêu đề `font-semibold`, `tracking-tight`, line-height chặt.
- Kích thước chữ:
  - Hero: `text-5xl md:text-6xl`
  - H1 trong app: `text-2xl`
  - Tiêu đề card: `text-lg`
  - Nội dung: `text-base`
  - Số KPI: `text-4xl font-light`

## Bố cục và component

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
