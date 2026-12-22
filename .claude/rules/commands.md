# Lệnh thường dùng

Cổng và tên project Docker Compose đọc từ `.env` ở gốc repo (`FRONTEND_PORT`, `BACKEND_PORT`, `POSTGRES_PORT`, `MAILPIT_SMTP_PORT`, `MAILPIT_UI_PORT`, `COMPOSE_PROJECT_NAME`). Số cổng dưới đây là mặc định; trong worktree dùng giá trị trong `.env` của worktree đó (xem `docs/ARCHITECTURE.md` §13.1). Không hard-code cổng ở nơi khác.

```bash
docker compose up -d                 # chạy PostgreSQL (cổng 5432) và Mailpit, hộp thư thử (http://localhost:8025)

# backend/
./gradlew bootRun                    # chạy API (http://localhost:${BACKEND_PORT}, mặc định 8080)
./gradlew test                       # unit + integration test (cần Docker cho Testcontainers)
./gradlew build

# frontend/
pnpm install
pnpm dev                             # http://localhost:${FRONTEND_PORT} (mặc định 3000), /api được rewrite sang backend
pnpm lint
pnpm typecheck
pnpm test                            # Vitest
pnpm test:e2e                        # Playwright
```

Trước khi báo xong một thay đổi: chạy test và lint của phía bị ảnh hưởng.
