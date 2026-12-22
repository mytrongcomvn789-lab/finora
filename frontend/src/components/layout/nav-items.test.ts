import { expect, test } from "vitest";
import { isActive, MAIN_NAV, MOBILE_MENU_NAV, NAV, sectionTitle } from "./nav-items";

test("trang con thuộc mục cha, tên gần giống thì không", () => {
  expect(isActive("/wallets", "/wallets")).toBe(true);
  expect(isActive("/wallets/7", "/wallets")).toBe(true);
  expect(isActive("/wallets-old", "/wallets")).toBe(false);
});

test("lấy tên mục cho topbar", () => {
  expect(sectionTitle("/transactions/1/edit")).toBe("Giao dịch");
  expect(sectionTitle("/khong-co")).toBeUndefined();
});

test("trên điện thoại vẫn tới được mọi mục", () => {
  const onMobile = new Set([NAV.dashboard, NAV.transactions, NAV.budgets, ...MOBILE_MENU_NAV]);
  expect(MAIN_NAV.filter((item) => !onMobile.has(item))).toEqual([]);
});
