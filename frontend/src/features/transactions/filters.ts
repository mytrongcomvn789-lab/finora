import { isDate } from "@/lib/date";
import type { TransactionFilters, TransactionType } from "./types";

export const TRANSACTION_TYPES = ["EXPENSE", "INCOME", "TRANSFER", "ADJUSTMENT"] as const satisfies TransactionType[];
export const SORTS = ["transactionDate,desc", "transactionDate,asc", "amount,desc", "amount,asc"] as const;

/** Đọc bộ lọc từ thanh địa chỉ. Giá trị không hợp lệ bị bỏ qua, để liên kết hỏng vẫn mở được danh sách. */
export function parseFilters(params: URLSearchParams): TransactionFilters {
  const read = (name: string, valid: (value: string) => boolean) => {
    const value = params.get(name)?.trim();
    return value && valid(value) ? value : undefined;
  };
  const id = (name: string) => {
    const value = read(name, (text) => /^[1-9]\d{0,14}$/.test(text));
    return value === undefined ? undefined : Number(value);
  };
  const isAmount = (value: string) => /^\d{1,17}$/.test(value);

  const from = read("from", isDate);
  const minAmount = read("minAmount", isAmount);
  const types = TRANSACTION_TYPES.filter((type) => params.getAll("type").includes(type));
  return {
    from,
    to: read("to", (value) => isDate(value) && (!from || from <= value)),
    type: types.length > 0 ? types : undefined,
    walletId: id("walletId"),
    categoryId: id("categoryId"),
    minAmount,
    maxAmount: read("maxAmount", (value) => isAmount(value) && (!minAmount || BigInt(minAmount) <= BigInt(value))),
    q: read("q", () => true)?.slice(0, 100),
    sort: read("sort", (value) => SORTS.some((sort) => sort === value)),
    // Trên thanh địa chỉ, trang đếm từ 1
    page: (id("page") ?? 1) - 1 || undefined,
  };
}

export function toSearch({ page, ...filters }: TransactionFilters): string {
  const params = new URLSearchParams();
  for (const [name, value] of Object.entries(filters)) {
    for (const item of Array.isArray(value) ? value : [value]) if (item !== undefined && item !== "") params.append(name, String(item));
  }
  if (page) params.set("page", String(page + 1));
  const text = params.toString();
  return text && `?${text}`;
}

/** Có đang lọc không; thứ tự và số trang không tính là lọc. */
export function hasFilters(filters: TransactionFilters): boolean {
  return toSearch({ ...filters, page: undefined, sort: undefined }) !== "";
}

/** Trang quay về sau khi lưu; chỉ nhận trang danh sách giao dịch, trang ví, ngân sách, mục tiêu và trang tổng quan. */
export function returnPath(value: string | null): string {
  return value && /^\/(transactions|wallets|budgets|goals|dashboard)([/?]|$)/.test(value) ? value : "/transactions";
}

export function editPath(id: number, returnTo: string): string {
  return `/transactions/${id}/edit?returnTo=${encodeURIComponent(returnTo)}`;
}
