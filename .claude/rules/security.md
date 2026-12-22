# Bảo mật

## Cô lập dữ liệu

- Người dùng hiện tại lấy từ session, không bao giờ lấy từ request body/param.
- Mọi truy vấn repository đều lọc theo `userId`, kể cả `findById`, update, delete.
- Trả 404 (không phải 403) khi tài nguyên không thuộc người dùng.

## Xác thực

- Xác thực bằng session (Spring Session JDBC), cookie HttpOnly `SameSite=Lax`, bật CSRF.
- Rate limit cho login/register/forgot-password.

## Secrets

- Secrets (DB, SMTP, R2) chỉ lấy từ biến môi trường; không hard-code, không commit `.env`.
- Thêm biến môi trường mới thì cập nhật `.env.example`.
