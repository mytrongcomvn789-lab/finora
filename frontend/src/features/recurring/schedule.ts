import { weekdayOf } from "@/lib/date";
import { vi } from "@/messages/vi";
import type { Execution, Frequency } from "./types";

/** Lịch luôn tính từ ngày bắt đầu: "Ngày 15 hằng tháng", "Thứ Hai hằng tuần". */
export function describeSchedule(frequency: Frequency, startDate: string): string {
  const [, month, day] = startDate.split("-").map(Number);
  switch (frequency) {
    case "DAILY": return vi.recurring.schedule.daily;
    case "WEEKLY": return vi.recurring.schedule.weekly(vi.recurring.schedule.weekdays[weekdayOf(startDate)]);
    case "MONTHLY": return vi.recurring.schedule.monthly(day);
    case "YEARLY": return vi.recurring.schedule.yearly(day, month);
  }
}

/** Tháng ngắn hơn, hoặc năm không nhuận, thì ghi vào ngày cuối tháng. */
export function mayFallOnMonthEnd(frequency: Frequency, startDate: string): boolean {
  return (frequency === "MONTHLY" && Number(startDate.slice(8)) > 28) || (frequency === "YEARLY" && startDate.endsWith("-02-29"));
}

/** Các kỳ còn xác nhận được, sắp hết hạn trước. */
export function pendingOf<T extends { execution: Execution }>(items: T[], today: string): T[] {
  const deadline = ({ execution }: T) => execution.expiresOn ?? "";
  return items
    .filter((item) => item.execution.status === "PENDING_CONFIRMATION" && deadline(item) > today)
    .sort((a, b) => deadline(a).localeCompare(deadline(b)) || a.execution.scheduledDate.localeCompare(b.execution.scheduledDate));
}
