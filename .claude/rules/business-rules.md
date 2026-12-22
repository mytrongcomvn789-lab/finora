# Quy tắc nghiệp vụ tài chính (bắt buộc)

Nguồn gốc: `docs/PRD.md` và Phụ lục A của PRD. Không tự đặt ra quy tắc nghiệp vụ mới; gặp chỗ PRD chưa rõ thì hỏi.

## Tiền

- `BigDecimal` trong Java, `NUMERIC(19,2)` trong DB. **Không bao giờ dùng `double`/`float`** (kể cả trong test).
- Trong JSON, tiền là **chuỗi** (`"1250000.00"`).
- Frontend không làm phép tính tài chính quan trọng; chỉ định dạng hiển thị.
- **Chỉ VND** trong MVP; vẫn có cột `currency` mặc định `'VND'`.

## Sổ cái và số dư

- Mọi thay đổi số dư đi qua `ledger_entries`.
- `INCOME` sinh +1 bút toán, `EXPENSE` −1, `TRANSFER` −nguồn/+đích, `ADJUSTMENT` ±1.
- `wallets.current_balance` là cache, cập nhật trong **cùng DB transaction**. Khoá các ví liên quan (`SELECT ... FOR UPDATE`) theo thứ tự id.
- Sửa hoặc xoá giao dịch: xoá bút toán cũ, tạo lại bút toán mới. Dùng một service chung cho mọi loại giao dịch, không viết logic cộng/trừ riêng ở từng nơi.
- Nghiệp vụ nhiều bước phải nằm trong `@Transactional` ở tầng service.

## Thu và chi

- Báo cáo, dashboard và ngân sách chỉ tính `INCOME`/`EXPENSE`.
- `TRANSFER` và `ADJUSTMENT` không bao giờ được tính là thu hay chi.
- Dashboard, báo cáo và file xuất dùng chung một service tính toán.

## Tiết kiệm

- Mỗi mục tiêu gắn 1 ví `SAVINGS`, tiến độ = số dư ví đó.
- Góp và rút là `TRANSFER`, kèm bản ghi `goal_contributions` luôn đi theo giao dịch (sửa, xoá, hoàn tác).
- Ví `SAVINGS` **không được âm**; kiểm tra điều này trong service sổ cái chung, không chỉ ở màn Mục tiêu. Ví thường vẫn được âm.

## Chống trùng

- Tạo giao dịch/đóng góp nhận `clientRequestId` (UUID), unique `(user_id, client_request_id)`.
- Giao dịch định kỳ unique `(recurring_transaction_id, scheduled_date)`.

## Xoá giao dịch

- Xoá giao dịch là xoá mềm (`deleted_at`, `@SQLRestriction`), cho phép hoàn tác.

## Thời gian

- `TIMESTAMPTZ` cho thời điểm, `DATE` cho ngày giao dịch.
- Mọi khoảng "hôm nay/tuần/tháng" tính theo `Asia/Ho_Chi_Minh`, tuần bắt đầu thứ Hai.
- Dùng `Clock` được inject để test được.
