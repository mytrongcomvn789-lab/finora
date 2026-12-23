import type { BucketUnit, CategoryTotal } from "@/features/reports/types";
import { formatDate, type DateFormat } from "@/lib/date";
import { addMoney, formatMoneyCompact, type NumberFormat } from "@/lib/money";
import { vi } from "@/messages/vi";

const MAX_SLICES = 6;

/** Chỉ để tính chiều cao trên hình; chữ số hiển thị luôn lấy từ chuỗi gốc. */
export const toPlot = (amount: string) => Number(amount);

export const axisMoney = (value: number, format: NumberFormat) => formatMoneyCompact(BigInt(Math.round(value)).toString(), { format });

/** `2026-07` hoặc `2026-07-01` → `07/2026` */
export const monthLabel = (month: string) => `${month.slice(5, 7)}/${month.slice(0, 4)}`;

/** Nhãn ngắn dưới trục: `21/12`, hoặc `12-21` khi người dùng chọn kiểu năm-tháng-ngày. */
export function bucketTick(bucket: string, unit: BucketUnit, format: DateFormat): string {
  if (unit === "MONTH") return monthLabel(bucket);
  return format === "DD_MM_YYYY" ? formatDate(bucket, format).slice(0, 5) : bucket.slice(5);
}

export const bucketLabel = (bucket: string, unit: BucketUnit, format: DateFormat) =>
  unit === "MONTH" ? monthLabel(bucket) : formatDate(bucket, format);

/** `"35.23"` → `35,2%` */
export function percentLabel(percent: string, format: NumberFormat): string {
  const text = Number(percent).toFixed(1).replace(/\.0$/, "");
  return `${format === "DOT_GROUPING" ? text.replace(".", ",") : text}%`;
}

export type Slice = Pick<CategoryTotal, "name" | "color" | "total" | "percent"> & { category?: CategoryTotal };

/** Nhiều hơn 6 danh mục thì gộp phần còn lại, vì lát quá nhỏ không đọc được. */
export function toSlices(categories: CategoryTotal[]): Slice[] {
  const slices: Slice[] = categories.slice(0, MAX_SLICES).map((category) => ({ ...category, category }));
  const rest = categories.slice(MAX_SLICES);
  if (rest.length > 0) {
    slices.push({
      name: vi.charts.otherCategories(rest.length),
      color: "var(--chart-muted)",
      total: rest.map(({ total }) => total).reduce(addMoney),
      percent: rest.map(({ percent }) => percent).reduce(addMoney),
    });
  }
  return slices;
}
