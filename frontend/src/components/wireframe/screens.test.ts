import { expect, test } from "vitest";
import { NAV } from "@/components/layout/nav-items";
import { findScreen, SCREENS } from "./screens";

test("tìm bản phác theo đường dẫn", () => {
  expect(findScreen(["wallets", "7"])).toBe(SCREENS["wallets/[id]"]);
  expect(findScreen(["transactions", "new"])).toBe(SCREENS["transactions/new"]);
  expect(findScreen(["transactions", "7", "edit"])).toBe(SCREENS["transactions/[id]/edit"]);
  for (const path of [["khong-co"], ["wallets", "7", "x"], ["toString"], ["categories", "1"]]) expect(findScreen(path)).toBeUndefined();
});

// Trang đã làm xong; Playwright kiểm tra chúng mở được
const DONE = new Set(["/profile", "/settings"]);

test("mọi mục điều hướng chưa làm đều có bản phác", () => {
  for (const { href } of Object.values(NAV).filter(({ href }) => !DONE.has(href))) expect(findScreen(href.slice(1).split("/")), href).toBeDefined();
});
