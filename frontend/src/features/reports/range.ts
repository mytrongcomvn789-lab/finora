import { isDate } from "@/lib/date";

export const RANGES = ["TODAY", "THIS_WEEK", "THIS_MONTH", "LAST_MONTH", "CUSTOM"] as const;
export type RangeName = (typeof RANGES)[number];
/** Backend tự tính ngày của các khoảng có sẵn, nên chỉ `CUSTOM` gửi kèm ngày. */
export type OverviewRange = { range: Exclude<RangeName, "CUSTOM"> } | { range: "CUSTOM"; from: string; to: string };

/** Đọc khoảng thời gian trên thanh địa chỉ; thiếu hoặc sai thì là tháng này. */
export function parseRange(params: URLSearchParams): OverviewRange {
  const range = RANGES.find((name) => name === params.get("range")) ?? "THIS_MONTH";
  if (range !== "CUSTOM") return { range };
  const from = params.get("from") ?? "";
  const to = params.get("to") ?? "";
  return isDate(from) && isDate(to) && from <= to ? { range, from, to } : { range: "THIS_MONTH" };
}

export function rangeSearch(range: OverviewRange): string {
  return range.range === "THIS_MONTH" ? "" : `?${new URLSearchParams(range)}`;
}
