# Kiểm thử

## Backend

- Unit test service bằng Mockito.
- Integration test với Testcontainers PostgreSQL cho sổ cái/số dư, cô lập dữ liệu, chống trùng và giao dịch định kỳ.
- Mỗi lỗi nghiệp vụ tài chính sửa xong phải có test tái hiện.

## Frontend

- Vitest + Testing Library cho component và logic; Playwright cho luồng end-to-end.

## Trước khi báo xong

- Chạy test và lint của phía bị ảnh hưởng (lệnh ở `commands.md`).
