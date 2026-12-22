---
paths:
  - "frontend/**"
---

# Quy ước frontend

- TypeScript strict, không dùng `any`.
- Dữ liệu server qua TanStack Query; form bằng React Hook Form + Zod. Schema Zod khớp với DTO backend.
- Gọi API qua `lib/api-client.ts` (đường dẫn tương đối `/api/v1/...`, tự gửi CSRF token).
- Component tên PascalCase, file kebab-case (`transaction-table.tsx`). Gộp class bằng `cn()`; biến thể dùng `cva`.
- Mỗi màn hình có đủ trạng thái loading, empty, error và phản hồi khi thao tác thành công.
- Giao diện tiếng Việt; chuỗi UI gom vào một chỗ.

## Định dạng hiển thị

- Tiền hiển thị bằng `Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })` → `1.250.000 ₫`.
- Số lớn trên dashboard có thể rút gọn (`1,2 tr`, `3,5 tỷ`).
- Ngày dạng `21/12/2026`, gần thì dùng "Hôm nay", "Hôm qua".
