import { describe, expect, it } from "vitest";
import { parseReport, reportQuery, reportSearch } from "./filters";

const parse = (search: string, today = "2026-12-24") => parseReport(new URLSearchParams(search), today);

describe("bộ lọc báo cáo", () => {
  it("mặc định là thu chi của trọn tháng này, địa chỉ để trống", () => {
    const filters = parse("");
    expect(filters).toMatchObject({ tab: "income-expense", range: "THIS_MONTH", from: "2026-12-01", to: "2026-12-31" });
    expect(reportSearch(filters)).toBe("");
  });

  it.each([
    ["LAST_MONTH", "2026-01-15", "2025-12-01", "2025-12-31"],
    ["THIS_MONTH", "2028-02-10", "2028-02-01", "2028-02-29"],
    ["THIS_YEAR", "2026-12-24", "2026-01-01", "2026-12-31"],
    ["LAST_YEAR", "2026-12-24", "2025-01-01", "2025-12-31"],
  ])("khoảng nhanh %s vào %s", (range, today, from, to) => {
    expect(parse(`range=${range}`, today)).toMatchObject({ range, from, to });
  });

  it("đọc lại được đúng những gì đã ghi lên địa chỉ", () => {
    const search = "?tab=cash-flow&range=CUSTOM&from=2026-10-01&to=2026-11-15&walletId=3&categoryId=7&type=INCOME&page=2";
    expect(parse(search).page).toBe(1);
    expect(reportSearch(parse(search))).toBe(search);
  });

  it.each(["range=CUSTOM&from=2026-12-10&to=2026-12-01", "range=CUSTOM&from=2026-02-30&to=2026-03-01", "range=CUSTOM", "range=x&tab=y&type=TRANSFER&walletId=-1&categoryId=abc&page=0"])(
    "bỏ qua giá trị không hợp lệ: %s",
    (search) => expect(reportSearch(parse(search))).toBe(""),
  );

  it("chỉ gửi bộ lọc mà tab đang xem có hiện", () => {
    const query = (tab: string, rest = "&walletId=3&categoryId=7&type=INCOME") => reportQuery(parse(`tab=${tab}${rest}`));
    const dates = { from: "2026-12-01", to: "2026-12-31" };
    expect(query("income-expense")).toEqual({ ...dates, walletId: 3, categoryId: 7, type: "INCOME" });
    expect(query("cash-flow")).toEqual({ ...dates, walletId: 3, categoryId: 7, type: "INCOME" });
    expect(query("category")).toEqual({ ...dates, walletId: 3, categoryType: "INCOME" });
    expect(query("category", "")).toMatchObject({ categoryType: "EXPENSE" });
    expect(query("wallet")).toEqual({ ...dates, walletId: 3 });
  });
});
