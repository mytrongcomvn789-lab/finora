import { expect, it } from "vitest";
import { editPath, hasFilters, parseFilters, returnPath, toSearch } from "./filters";

const parse = (search: string) => JSON.parse(JSON.stringify(parseFilters(new URLSearchParams(search))));

it("đọc và ghi lại đúng bộ lọc trên thanh địa chỉ", () => {
  const search = "?from=2026-12-01&to=2026-12-22&type=EXPENSE&type=INCOME&walletId=7&categoryId=15&minAmount=1000&maxAmount=5000&q=ph%E1%BB%9F&sort=amount%2Cdesc&page=3";
  expect(parse(search)).toEqual({
    from: "2026-12-01", to: "2026-12-22", type: ["EXPENSE", "INCOME"], walletId: 7, categoryId: 15,
    minAmount: "1000", maxAmount: "5000", q: "phở", sort: "amount,desc", page: 2,
  });
  expect(toSearch(parse(search))).toBe(search);
});

it("bỏ qua giá trị hỏng để không bị backend từ chối cả danh sách", () => {
  expect(parse("?from=2026-02-30&to=abc&type=X&walletId=-1&categoryId=1e3&minAmount=1.5&maxAmount=-2&q=%20&sort=id,desc&page=0")).toEqual({});
  expect(parse("?from=2026-12-22&to=2026-12-01&minAmount=5000&maxAmount=1000&page=1")).toEqual({ from: "2026-12-22", minAmount: "5000" });
});

it("thứ tự và số trang không tính là đang lọc", () => {
  expect(hasFilters({ sort: "amount,asc", page: 2 })).toBe(false);
  expect(hasFilters({ type: [] })).toBe(false);
  expect(hasFilters({ q: "a" })).toBe(true);
});

it("chỉ quay về các trang có danh sách giao dịch", () => {
  const back = "/transactions?q=a&page=2";
  expect(returnPath(new URL(editPath(5, back), "http://x").searchParams.get("returnTo"))).toBe(back);
  for (const path of ["/wallets/7", "/budgets/3", "/goals/4", "/dashboard", "/dashboard?range=TODAY"]) expect(returnPath(path)).toBe(path);
  for (const bad of [null, "", "//evil.com", "https://evil.com", "/transactionsx", "/settings"]) expect(returnPath(bad)).toBe("/transactions");
});
