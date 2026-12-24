import { addDays, addMonths, isDate, todayInVietnam } from "@/lib/date";

export const REPORT_TABS = ["income-expense", "category", "cash-flow", "wallet"] as const;
export type ReportTab = (typeof REPORT_TABS)[number];
export const REPORT_RANGES = ["THIS_MONTH", "LAST_MONTH", "THIS_YEAR", "LAST_YEAR", "CUSTOM"] as const;
export type ReportRangeName = (typeof REPORT_RANGES)[number];
export type FlowType = "INCOME" | "EXPENSE";

export type ReportFilters = {
  tab: ReportTab;
  range: ReportRangeName;
  /** Luôn có sẵn ngày, kể cả khi `range` là khoảng chọn nhanh. */
  from: string;
  to: string;
  walletId?: number;
  categoryId?: number;
  type?: FlowType;
  /** Trang của bảng biến động số dư, đếm từ 0. */
  page?: number;
};

/** Luôn là trọn tháng hoặc trọn năm, như trang Tổng quan, để số ở hai nơi khớp nhau kể cả khi có giao dịch ghi trước ngày. */
export function rangeDates(range: Exclude<ReportRangeName, "CUSTOM">, today: string = todayInVietnam()): { from: string; to: string } {
  const monthStart = `${today.slice(0, 8)}01`;
  const yearStart = `${today.slice(0, 4)}-01-01`;
  const [start, months] = ({
    THIS_MONTH: [monthStart, 1],
    LAST_MONTH: [addMonths(monthStart, -1), 1],
    THIS_YEAR: [yearStart, 12],
    LAST_YEAR: [addMonths(yearStart, -12), 12],
  } as const)[range];
  return { from: start, to: addDays(addMonths(start, months), -1) };
}

/** Đọc bộ lọc trên thanh địa chỉ. Giá trị không hợp lệ bị bỏ qua, để liên kết hỏng vẫn mở được báo cáo. */
export function parseReport(params: URLSearchParams, today?: string): ReportFilters {
  const id = (name: string) => {
    const value = params.get(name) ?? "";
    return /^[1-9]\d{0,14}$/.test(value) ? Number(value) : undefined;
  };
  const from = params.get("from") ?? "";
  const to = params.get("to") ?? "";
  const named = REPORT_RANGES.find((range) => range === params.get("range")) ?? "THIS_MONTH";
  const range = named === "CUSTOM" && !(isDate(from) && isDate(to) && from <= to) ? "THIS_MONTH" : named;
  return {
    tab: REPORT_TABS.find((tab) => tab === params.get("tab")) ?? "income-expense",
    range,
    ...(range === "CUSTOM" ? { from, to } : rangeDates(range, today)),
    walletId: id("walletId"),
    categoryId: id("categoryId"),
    type: (["INCOME", "EXPENSE"] as const).find((type) => type === params.get("type")),
    // Trên thanh địa chỉ, trang đếm từ 1
    page: (id("page") ?? 1) - 1 || undefined,
  };
}

export function reportSearch({ tab, range, from, to, walletId, categoryId, type, page }: ReportFilters): string {
  const params = new URLSearchParams();
  if (tab !== "income-expense") params.set("tab", tab);
  if (range !== "THIS_MONTH") params.set("range", range);
  if (range === "CUSTOM") {
    params.set("from", from);
    params.set("to", to);
  }
  if (walletId) params.set("walletId", String(walletId));
  if (categoryId) params.set("categoryId", String(categoryId));
  if (type) params.set("type", type);
  if (page) params.set("page", String(page + 1));
  const text = params.toString();
  return text && `?${text}`;
}

/** Báo cáo danh mục luôn xem một phía; chưa chọn thì là chi. */
export const categoryTypeOf = ({ type }: ReportFilters): FlowType => type ?? "EXPENSE";

/** Tham số gửi backend: chỉ gồm bộ lọc mà tab đang xem có hiện, dùng cho cả báo cáo lẫn file xuất. */
export function reportQuery(filters: ReportFilters) {
  const { tab, from, to, walletId, categoryId, type } = filters;
  switch (tab) {
    case "income-expense":
    case "cash-flow": return { from, to, walletId, categoryId, type };
    case "category": return { from, to, walletId, categoryType: categoryTypeOf(filters) };
    case "wallet": return { from, to, walletId };
  }
}
