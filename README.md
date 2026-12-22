# Finora

Website quản lý tài chính cá nhân: theo dõi thu chi, ví, ngân sách, mục tiêu tiết kiệm, giao dịch định kỳ và báo cáo. Tiền tệ: VND.

> Dự án đang ở giai đoạn 1 (dựng nền tảng). Hiện chạy được database local, khung backend, khung giao diện và bản phác các màn hình, chưa có tính năng.

## Chạy trên máy

Cần có Docker (Docker Desktop trên Windows/macOS, đang mở), JDK 21, Node.js 22 trở lên và pnpm (`npm install -g pnpm`).

1. Tạo file `.env` từ mẫu:

   ```bash
   cp .env.example .env
   ```

2. Mở `.env`, thay các giá trị `change-me...` đang dùng:
   - `POSTGRES_PASSWORD`: mật khẩu tự đặt cho database local.
   - `PROXY_SHARED_SECRET`: chuỗi ngẫu nhiên, tạo bằng `openssl rand -hex 32`.

3. Chạy PostgreSQL và đợi tới khi sẵn sàng:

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

Kiểm tra frontend: `pnpm lint`, `pnpm typecheck`, `pnpm test`, `pnpm test:e2e` trong `frontend/`. Lần đầu chạy `test:e2e` cần `pnpm exec playwright install chromium`. `test:e2e` cần PostgreSQL đang chạy và tự khởi động backend, frontend nếu chưa chạy.

Thử đăng nhập giả (tạm thời, xoá ở giai đoạn 2): đặt `SPRING_PROFILES_ACTIVE=local,spike` trong `.env`, chạy lại backend rồi mở `http://localhost:3000/spike`. Không bật `spike` khi đã có dữ liệu thật.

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

- **Cổng 5432 đã bị chiếm:** đổi `POSTGRES_PORT` trong `.env` rồi chạy lại bước 3.
- **Đổi `POSTGRES_PASSWORD` sau lần chạy đầu:** không có tác dụng, vì mật khẩu được lưu cùng dữ liệu. Đổi bằng `ALTER USER` trong `psql`, hoặc xoá dữ liệu và tạo lại.
- **Chạy nhiều worktree cùng lúc:** xem mục dưới.

## Chạy nhiều bản cùng lúc (git worktree)

Mỗi worktree có cổng, database và phiên đăng nhập riêng. Ví dụ với tính năng `budget`, chạy từ thư mục chính bằng Git Bash:

1. Tạo worktree và `.env` riêng:

   ```bash
   git worktree add -b feature/budget .claude/worktrees/budget main
   sed -e 's/^COMPOSE_PROJECT_NAME=.*/COMPOSE_PROJECT_NAME=finora-budget/' \
       -e 's/^FRONTEND_PORT=.*/FRONTEND_PORT=3010/' \
       -e 's/^BACKEND_PORT=.*/BACKEND_PORT=8090/' \
       -e 's/^POSTGRES_PORT=.*/POSTGRES_PORT=5442/' \
       -e 's|^APP_BASE_URL=.*|APP_BASE_URL=http://budget.localhost:3010|' \
       .env > .claude/worktrees/budget/.env
   ```

   Worktree thứ hai cộng thêm 10 vào mỗi cổng (`3020`, `8100`, `5452`).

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
- [Hướng dẫn cho Claude Code](CLAUDE.md): stack, cấu trúc thư mục, quy tắc nghiệp vụ, design system

## Công nghệ

- Frontend: Next.js, TypeScript, Tailwind CSS, shadcn/ui
- Backend: Java 21, Spring Boot 4, Spring Security, Spring Data JPA, Flyway
- Database: PostgreSQL
