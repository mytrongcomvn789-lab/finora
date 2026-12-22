import { expect, test } from "vitest";
import { NAV } from "@/components/layout/nav-items";
import { findScreen, SCREENS } from "./screens";

test("tìm bản phác theo đường dẫn", () => {
  expect(findScreen(["wallets", "7"])).toBe(SCREENS["wallets/[id]"]);
  expect(findScreen(["transactions", "new"])).toBe(SCREENS["transactions/new"]);
  expect(findScreen(["transactions", "7", "edit"])).toBe(SCREENS["transactions/[id]/edit"]);
  for (const path of [["khong-co"], ["wallets", "7", "x"], ["toString"], ["settings", "1"]]) expect(findScreen(path)).toBeUndefined();
});

test("mọi mục điều hướng đều có trang", () => {
  for (const { href } of Object.values(NAV)) expect(findScreen(href.slice(1).split("/")), href).toBeDefined();
});
