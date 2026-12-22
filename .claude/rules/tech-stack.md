# Tech stack

- **Frontend**: Next.js (App Router) + TypeScript (strict), Tailwind CSS, shadcn/ui, TanStack Query, React Hook Form + Zod, Recharts, lucide-react. Package manager **pnpm**.
- **Backend**: Java 21, Spring Boot 3, Spring Security + Spring Session JDBC, Spring Data JPA/Hibernate, Bean Validation, Flyway, springdoc-openapi. Build bằng **Gradle (Kotlin DSL)**.
- **Database**: PostgreSQL.
- **Test**: JUnit 5 + Mockito + Testcontainers (backend); Vitest + Testing Library + Playwright (frontend).
- **Hạ tầng**: Docker Compose cho local; frontend deploy Vercel, backend deploy VPS.

## Dependency

- Phiên bản các thư viện được cố định trong `build.gradle.kts` và `package.json`.
- Không thêm dependency mới nếu chưa cần; hỏi trước khi thêm thư viện lớn.
