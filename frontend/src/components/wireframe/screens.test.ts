import { expect, test } from "vitest";
import { NAV } from "@/components/layout/nav-items";
import { findScreen, SCREENS } from "./screens";

test("tìm bản phác theo đường dẫn", () => {
  expect(findScreen(["goals", "7"])).toBe(SCREENS["goals/[id]"]);
  expect(findScreen(["reports"])).toBe(SCREENS.reports);
  for (const path of [["khong-co"], ["goals", "7", "x"], ["toString"], ["reports", "1"]]) expect(findScreen(path)).toBeUndefined();
});

// Trang đã làm xong; Playwright kiểm tra chúng mở được
const DONE = new Set(["/dashboard", "/profile", "/settings", "/wallets", "/categories", "/transactions", "/budgets"]);

test("mọi mục điều hướng chưa làm đều có bản phác", () => {
  for (const { href } of Object.values(NAV).filter(({ href }) => !DONE.has(href))) expect(findScreen(href.slice(1).split("/")), href).toBeDefined();
});
