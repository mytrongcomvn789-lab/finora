# Cấu trúc thư mục

```
finora/
├── CLAUDE.md
├── README.md
├── .gitignore
├── .env.example                # mẫu biến môi trường, không chứa giá trị thật
├── docker-compose.yml          # PostgreSQL (và các dịch vụ phụ) cho local
├── .claude/rules/              # quy tắc cho Claude Code, chia theo chủ đề
├── docs/
│   ├── PRD.md
│   ├── ARCHITECTURE.md
│   ├── DATABASE.md             # ERD (Mermaid) + mô tả bảng
│   ├── API_SPECIFICATION.md
│   ├── UI_GUIDELINES.md
│   ├── DEVELOPMENT_ROADMAP.md
│   ├── DEPLOYMENT.md           # cài server, deploy, sao lưu, khôi phục
│   └── prompts/                # các prompt dùng để giao việc cho Claude Code
├── frontend/                   # Next.js
│   └── src/
│       ├── app/
│       │   ├── (marketing)/    # trang giới thiệu
│       │   ├── (auth)/         # đăng nhập, đăng ký, quên/đặt lại mật khẩu
│       │   └── (app)/          # khu vực đã đăng nhập
│       ├── components/
│       │   ├── ui/             # component shadcn đã chỉnh theo design system
│       │   └── <feature>/
│       ├── features/<feature>/ # hooks TanStack Query, schema Zod, API client theo module
│       └── lib/                # money.ts, date.ts, api-client.ts
├── backend/                    # Spring Boot
│   └── src/main/java/.../finora/
│       ├── common/             # exception handler, ProblemDetail, money, time, security utils
│       ├── config/
│       └── <module>/           # auth, user, wallet, category, transaction, ledger, budget,
│                               # savings, recurring, report, notification, settings
│           ├── controller/
│           ├── service/
│           ├── repository/
│           ├── entity/
│           └── dto/
│   └── src/main/resources/db/migration/   # Flyway: V1__init.sql, V2__...
├── scripts/                    # script cho máy phát triển (khôi phục dữ liệu local)
├── deploy/                     # chạy production trên VPS: Compose, Caddy, sao lưu, script deploy (docs/DEPLOYMENT.md)
└── design-reference/           # ảnh tham khảo design, chỉ có trên máy, không commit
```

Backend tổ chức **theo module nghiệp vụ** (package-by-feature); bên trong mỗi module tách controller/service/repository/entity/dto.
