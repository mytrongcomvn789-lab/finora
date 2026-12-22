# Lệnh thường dùng

```bash
docker compose up -d                 # chạy PostgreSQL local

# backend/
./gradlew bootRun                    # chạy API (http://localhost:8080)
./gradlew test                       # unit + integration test (cần Docker cho Testcontainers)
./gradlew build

# frontend/
pnpm install
pnpm dev                             # http://localhost:3000, /api được rewrite sang backend
pnpm lint
pnpm typecheck
pnpm test                            # Vitest
pnpm test:e2e                        # Playwright
```

Trước khi báo xong một thay đổi: chạy test và lint của phía bị ảnh hưởng.
