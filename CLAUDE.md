# CLAUDE.md

Hướng dẫn cho Claude Code khi làm việc trong repo này.

## Tổng quan dự án

**Finora** là website quản lý tài chính cá nhân cho người Việt, chỉ dùng tiền VND. Các module: xác thực, dashboard, ví, danh mục, giao dịch, ngân sách, mục tiêu tiết kiệm, giao dịch định kỳ, báo cáo/xuất file, thông báo, cài đặt.

- Yêu cầu sản phẩm: [docs/PRD.md](docs/PRD.md). **Phụ lục A** của PRD ghi các quyết định thiết kế đã chốt, phải tuân theo. Không tự đặt ra quy tắc nghiệp vụ mới; gặp chỗ PRD chưa rõ thì hỏi.
- Đây là dự án cá nhân, không có hạn chót. Ưu tiên làm đúng và chắc hơn làm nhanh.

## Quy tắc chi tiết

Quy tắc được chia theo chủ đề trong [.claude/rules/](.claude/rules/). Claude Code tự nạp các file này.

Luôn nạp:

| File | Chủ đề |
|---|---|
| [tech-stack.md](.claude/rules/tech-stack.md) | Công nghệ và chính sách thêm dependency |
| [project-structure.md](.claude/rules/project-structure.md) | Cấu trúc thư mục monorepo |
| [commands.md](.claude/rules/commands.md) | Lệnh chạy, build, test |
| [business-rules.md](.claude/rules/business-rules.md) | Tiền, sổ cái, thu/chi, tiết kiệm, chống trùng, xoá mềm, thời gian |
| [security.md](.claude/rules/security.md) | Cô lập dữ liệu, xác thực, secrets |
| [testing.md](.claude/rules/testing.md) | Chiến lược và yêu cầu kiểm thử |
| [documentation.md](.claude/rules/documentation.md) | Ngôn ngữ và nguồn tham chiếu của tài liệu |

Chỉ nạp khi làm việc với file khớp đường dẫn:

| File | Áp dụng cho |
|---|---|
| [backend.md](.claude/rules/backend.md) | `backend/**` |
| [database-migrations.md](.claude/rules/database-migrations.md) | migration Flyway, entity |
| [frontend.md](.claude/rules/frontend.md) | `frontend/**` |
| [design-system.md](.claude/rules/design-system.md) | `frontend/**`, `docs/UI_GUIDELINES.md` |
