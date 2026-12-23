import { expect, it } from "vitest";
import { parseRange, rangeSearch } from "./range";

const parse = (search: string) => parseRange(new URLSearchParams(search));

it("đọc và ghi lại đúng khoảng thời gian trên thanh địa chỉ", () => {
  for (const search of ["", "?range=TODAY", "?range=LAST_MONTH", "?range=CUSTOM&from=2026-01-01&to=2026-03-31"]) expect(rangeSearch(parse(search))).toBe(search);
});

it("khoảng thiếu hoặc sai thì dùng tháng này", () => {
  for (const search of ["range=LẠ", "range=CUSTOM", "range=CUSTOM&from=2026-02-30&to=2026-03-01", "range=CUSTOM&from=2026-03-02&to=2026-03-01"])
    expect(parse(search), search).toEqual({ range: "THIS_MONTH" });
});
