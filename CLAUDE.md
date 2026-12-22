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
| [git-workflow.md](.claude/rules/git-workflow.md) | Nhánh, pull request, CI |

Chỉ nạp khi làm việc với file khớp đường dẫn:

| File | Áp dụng cho |
|---|---|
| [backend.md](.claude/rules/backend.md) | `backend/**` |
| [database-migrations.md](.claude/rules/database-migrations.md) | migration Flyway, entity |
| [frontend.md](.claude/rules/frontend.md) | `frontend/**` |
| [design-system.md](.claude/rules/design-system.md) | `frontend/**`, `docs/UI_GUIDELINES.md` |

## Agent team và sub-agent

Khi có từ 2 tính năng độc lập làm song song được, đề xuất dùng agent team và chờ đồng ý rồi mới lập. Quy trình và prompt mẫu: [docs/prompts/agent-teams.md](docs/prompts/agent-teams.md).

- Trưởng nhóm (phiên chính) tạo worktree, giữ file dùng chung và merge.
- Mỗi tính năng có một `feature-lead` làm trong worktree và nhánh riêng.
- Mỗi `feature-lead` dùng sub-agent của riêng mình: `backend-dev`, `frontend-dev`, `qa-tester`, `finance-reviewer`.

Các vai trò được định nghĩa trong [.claude/agents/](.claude/agents/).

## Git Worktrees Workflow

Khi cần phát triển nhiều tính năng song song:

1. Tạo worktree riêng cho mỗi tính năng: `git worktree add -b [feature] ../[project]-[feature]` (ví dụ: `git worktree add -b wallet ../finora-wallet`)
2. Mỗi worktree là thư mục độc lập: agent chỉ làm việc trong thư mục của mình
3. Mỗi agent chỉ sửa các file thuộc công việc được giao. Không sửa file không liên quan, kể cả file trung tâm hay file shared, trừ khi được yêu cầu rõ ràng. Nếu công việc bắt buộc phải sửa file ngoài phạm vi thì dừng lại và hỏi trước
4. Sau khi xong merge về `main` qua pull request, xoá worktree đã dùng: `git worktree remove ../[project]-[feature]`

Worktree của agent team đặt trong `.claude/worktrees/[feature]` thay vì `../[project]-[feature]`, để agent không phải xin quyền truy cập ngoài thư mục dự án.
