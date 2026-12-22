import { existsSync } from "node:fs";
import { fileURLToPath } from "node:url";

/**
 * Nạp .env ở gốc repo (chỉ có trên máy phát triển) và suy ra các giá trị dẫn xuất.
 * Biến môi trường đã có sẵn không bị ghi đè. Trên Vercel không có .env nên BACKEND_URL phải được khai báo.
 */
export function loadRootEnv() {
  const file = fileURLToPath(new URL("../../.env", import.meta.url));
  if (existsSync(file)) {
    process.loadEnvFile(file);
    process.env.BACKEND_URL ??= `http://localhost:${process.env.BACKEND_PORT ?? 8080}`;
  }
  return {
    frontendPort: Number(process.env.FRONTEND_PORT ?? 3000),
    backendUrl: process.env.BACKEND_URL,
  };
}
