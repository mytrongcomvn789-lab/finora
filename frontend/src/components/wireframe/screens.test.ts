import { expect, test } from "vitest";
import { NAV } from "@/components/layout/nav-items";
import { findScreen, SCREENS } from "./screens";

test("tìm bản phác theo đường dẫn", () => {
  expect(findScreen(["budgets", "7"])).toBe(SCREENS["budgets/[id]"]);
  expect(findScreen(["transactions", "new"])).toBe(SCREENS["transactions/new"]);
  expect(findScreen(["transactions", "7", "edit"])).toBe(SCREENS["transactions/[id]/edit"]);
  for (const path of [["khong-co"], ["budgets", "7", "x"], ["toString"], ["reports", "1"]]) expect(findScreen(path)).toBeUndefined();
});

// Trang đã làm xong; Playwright kiểm tra chúng mở được
const DONE = new Set(["/profile", "/settings", "/wallets", "/categories"]);

test("mọi mục điều hướng chưa làm đều có bản phác", () => {
  for (const { href } of Object.values(NAV).filter(({ href }) => !DONE.has(href))) expect(findScreen(href.slice(1).split("/")), href).toBeDefined();
});
