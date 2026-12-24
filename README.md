# Finora

Website quản lý tài chính cá nhân: theo dõi thu chi, ví, ngân sách, mục tiêu tiết kiệm, giao dịch định kỳ và báo cáo. Tiền tệ: VND.

> Các tính năng của MVP đã xong, trừ ảnh đại diện. Đang ở giai đoạn 8: đưa lên mạng.

## Chạy trên máy

Cần có Docker (Docker Desktop trên Windows/macOS, đang mở), JDK 21, Node.js 22 trở lên và pnpm (`npm install -g pnpm`).

1. Tạo file `.env` từ mẫu:

   ```bash
   cp .env.example .env
   ```

2. Mở `.env`, thay các giá trị `change-me...` đang dùng:
   - `POSTGRES_PASSWORD`: mật khẩu tự đặt cho database local.
   - `PROXY_SHARED_SECRET`: chuỗi ngẫu nhiên, tạo bằng `openssl rand -hex 32`.

3. Chạy PostgreSQL cùng hộp thư thử Mailpit và đợi tới khi sẵn sàng:

   ```bash
   docker compose up -d --wait
   ```

4. Chạy backend (terminal riêng):

   ```bash
   cd backend
   ./gradlew bootRun
   ```

   Tài liệu API: `http://localhost:8080/api/v1/swagger-ui` (cổng theo `BACKEND_PORT`).

5. Chạy frontend (terminal riêng):

   ```bash
   cd frontend
   pnpm install
   pnpm dev
   ```

   Mở `http://localhost:3000` (cổng theo `FRONTEND_PORT`).

Email ở máy phát triển không gửi đi thật mà vào Mailpit: mở `http://localhost:8025` (cổng theo `MAILPIT_UI_PORT`) để xem, ví dụ thư đặt lại mật khẩu.

Kiểm tra frontend: `pnpm lint`, `pnpm typecheck`, `pnpm test`, `pnpm test:e2e` trong `frontend/`. Lần đầu chạy `test:e2e` cần `pnpm exec playwright install chromium`. `test:e2e` cần PostgreSQL và Mailpit đang chạy và tự khởi động backend, frontend nếu chưa chạy. Tắt backend đang chạy trước khi chạy `test:e2e`: Playwright tự bật backend với bộ lập lịch định kỳ chạy vài giây một lần, còn backend mở sẵn chỉ chạy mỗi giờ nên test định kỳ sẽ lỗi.

Chạy test backend: `./gradlew test` trong `backend/`. Test tự tạo database tạm bằng Docker, không đụng tới database local.

Các lệnh hay dùng:

| Việc | Lệnh |
|---|---|
| Xem trạng thái | `docker compose ps` |
| Mở `psql` | `docker compose exec postgres psql -U finora -d finora` |
| Dừng, giữ dữ liệu | `docker compose down` |
| Dừng và **xoá toàn bộ dữ liệu** | `docker compose down -v` |

Xem dữ liệu bằng giao diện: dùng DBeaver hoặc pgAdmin, kết nối `localhost`, cổng `POSTGRES_PORT`, database, tài khoản và mật khẩu theo `.env`.

Lưu ý:

- **Cổng 5432 đã bị chiếm:** đổi `POSTGRES_PORT` trong `.env` rồi chạy lại bước 3. Cổng 1025 hoặc 8025 cũng vậy, với `MAILPIT_SMTP_PORT` và `MAILPIT_UI_PORT`.
- **Đổi `POSTGRES_PASSWORD` sau lần chạy đầu:** không có tác dụng, vì mật khẩu được lưu cùng dữ liệu. Đổi bằng `ALTER USER` trong `psql`, hoặc xoá dữ liệu và tạo lại.
- **Chạy nhiều worktree cùng lúc:** xem mục dưới.

## Sao lưu dữ liệu trên máy

Bật bằng cách thêm dòng này vào `.env`, rồi chạy lại `docker compose up -d --wait`:

```
COMPOSE_PROFILES=backup
```

Từ đó, mỗi ngày Docker được mở, dữ liệu được chép một lần vào thư mục `finora-backups/finora` trong thư mục người dùng (`C:\Users\<tên>` trên Windows). Giữ 30 ngày gần nhất, và bản của ngày 1 hằng tháng trong một năm.

| Việc | Lệnh |
|---|---|
| Sao lưu ngay | `docker compose exec backup backup` |
| Xem các bản đang có | `docker compose exec backup restore list` |
| Thử xem bản mới nhất có dùng được không | `docker compose exec backup restore drill` |
| Khôi phục (tắt backend trước) | `docker compose exec backup restore replace daily/finora-....dump` |

- **Hỏng ổ đĩa thì mất cả bản sao lưu**, vì chúng nằm cùng máy. Đặt `BACKUP_DIR` trong `.env` tới USB, ổ khác hoặc thư mục được đồng bộ lên mạng để tránh. File sao lưu không được mã hoá: ai mở được file là xem được toàn bộ thu chi.
- Khôi phục không xoá dữ liệu đang có mà đổi tên database cũ thành `finora_old_...`. Phiên đăng nhập không được sao lưu nên phải đăng nhập lại.
- `docker compose ps` báo `backup` là `unhealthy` nghĩa là sao lưu đang lỗi, xem `docker compose logs backup`.

## Chạy nhiều bản cùng lúc (git worktree)

Mỗi worktree có cổng, database và phiên đăng nhập riêng. Ví dụ với tính năng `budget`, chạy từ thư mục chính bằng Git Bash:

1. Tạo worktree và `.env` riêng (`.env` phải có đủ các dòng này, thiếu thì chép từ `.env.example`):

   ```bash
   git worktree add -b feature/budget .claude/worktrees/budget main
   sed -e 's/^COMPOSE_PROJECT_NAME=.*/COMPOSE_PROJECT_NAME=finora-budget/' \
       -e 's/^FRONTEND_PORT=.*/FRONTEND_PORT=3010/' \
       -e 's/^BACKEND_PORT=.*/BACKEND_PORT=8090/' \
       -e 's/^POSTGRES_PORT=.*/POSTGRES_PORT=5442/' \
       -e 's/^MAILPIT_SMTP_PORT=.*/MAILPIT_SMTP_PORT=1035/' \
       -e 's/^MAILPIT_UI_PORT=.*/MAILPIT_UI_PORT=8035/' \
       -e 's|^APP_BASE_URL=.*|APP_BASE_URL=http://budget.localhost:3010|' \
       .env > .claude/worktrees/budget/.env
   ```

   Worktree thứ hai cộng thêm 10 vào mỗi cổng (`3020`, `8100`, `5452`, `1045`, `8045`).

2. Trong thư mục worktree, chạy như các bước 3–5 ở trên. Database mới còn trống, backend tự tạo bảng khi khởi động.

3. Mở `http://budget.localhost:3010`, **không** mở `http://localhost:3010`: cookie không phân biệt cổng, nên dùng chung `localhost` thì đăng nhập bản này làm mất phiên của bản kia.

4. Xong việc: dừng backend và frontend của worktree, rồi xoá database trước khi xoá worktree. `down -v` xoá toàn bộ dữ liệu của worktree đó, nên kiểm tra đang đứng đúng thư mục:

   ```bash
   (cd .claude/worktrees/budget && docker compose down -v)
   rm -rf .claude/worktrees/budget/frontend/node_modules
   git worktree remove .claude/worktrees/budget
   ```

   Trên Windows phải xoá `node_modules` trước, nếu không Git báo `Directory not empty` và để sót thư mục.

Quy ước đầy đủ: [ARCHITECTURE.md §13.1](docs/ARCHITECTURE.md).

## Tài liệu

- [Yêu cầu sản phẩm (PRD)](docs/PRD.md)
- [Kiến trúc](docs/ARCHITECTURE.md), [cơ sở dữ liệu](docs/DATABASE.md), [API](docs/API_SPECIFICATION.md), [giao diện](docs/UI_GUIDELINES.md)
- [Lộ trình phát triển](docs/DEVELOPMENT_ROADMAP.md)
- [Triển khai và vận hành server](docs/DEPLOYMENT.md)
- [Hướng dẫn cho Claude Code](CLAUDE.md): stack, cấu trúc thư mục, quy tắc nghiệp vụ, design system

## Công nghệ

- Frontend: Next.js, TypeScript, Tailwind CSS, shadcn/ui
- Backend: Java 21, Spring Boot 4, Spring Security, Spring Data JPA, Flyway
- Database: PostgreSQL
