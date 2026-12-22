// Chạy Next.js với cổng và BACKEND_URL lấy từ .env ở gốc repo: node scripts/next.mjs <dev|build|start|typegen>
import { spawn } from "node:child_process";
import { createRequire } from "node:module";
import { loadRootEnv } from "./load-env.mjs";

const { frontendPort } = loadRootEnv();
const [command, ...args] = process.argv.slice(2);
if (command === "dev" || command === "start") args.push("-p", String(frontendPort));

const nextBin = createRequire(import.meta.url).resolve("next/dist/bin/next");
const child = spawn(process.execPath, [nextBin, command, ...args], { stdio: "inherit" });
for (const signal of ["SIGINT", "SIGTERM"]) process.on(signal, () => child.kill(signal));
child.on("exit", (code) => process.exit(code ?? 1));
