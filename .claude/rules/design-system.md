---
paths:
  - "frontend/**"
  - "docs/UI_GUIDELINES.md"
---

# Design system (quy tắc bắt buộc)

Chi tiết đầy đủ (token, component, biểu đồ, màn hình): [docs/UI_GUIDELINES.md](../../docs/UI_GUIDELINES.md). Khi hai nơi khác nhau, `UI_GUIDELINES.md` là chuẩn; sửa cả hai trong cùng thay đổi.

- Phong cách: tối giản, nền trắng, chữ gần đen, một màu nhấn indigo `#6366F1`, đường kẻ mảnh, bóng rất nhẹ. Chỉ lấy cảm hứng từ `design-reference/`, không sao chép logo, nội dung, bố cục.
- Màu chỉ qua CSS variable trong `globals.css` (`:root` và `.dark`), không hard-code mã màu trong component. Token: `UI_GUIDELINES.md` §2.1.
- Chữ link/chữ màu nhấn dùng `--accent-text`; chữ số tiền thu/chi dùng `--income`/`--expense`; không dùng `--chart-*` cho chữ.
- Tối đa một nút indigo nổi bật mỗi màn hình. Nút primary trong app là `--foreground`, `rounded-lg h-10`. Nền có chữ trắng dùng `--accent-solid`/`--expense-solid`, không dùng `--accent`/`--expense`.
- Xanh/đỏ/hổ phách chỉ cho số tiền và trạng thái, **luôn kèm** dấu `+`/`−` (ký tự U+2212) hoặc icon.
- Font Be Vietnam Pro qua `next/font`; số tiền và bảng dùng `tabular-nums`.
- Card `rounded-2xl` viền `--border` nền `--card`; input `h-10 rounded-lg`; bảng chỉ có đường kẻ ngang, số tiền căn phải.
- Biểu đồ: Recharts qua `components/charts/`, chỉ lưới ngang mảnh, không dải màu cầu vồng, dữ liệu đã tổng hợp ở backend.
- Icon lucide `stroke-width 1.5`. Chuyển động 150–200ms, tôn trọng `prefers-reduced-motion`.
- Mỗi màn hình có đủ loading (skeleton), empty, error, success.
- Tiếp cận: tương phản AA, focus ring luôn thấy, form có `label` và lỗi bằng chữ, vùng chạm ≥ 44px trên điện thoại.
- Thao tác nguy hiểm có `ConfirmDialog`; xoá giao dịch dùng toast hoàn tác 10 giây thay cho dialog.
- Hỗ trợ Sáng / Tối / Theo hệ thống; kiểm tra cả hai chế độ và viewport điện thoại trước khi báo xong.
