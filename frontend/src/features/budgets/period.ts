import { dateRanges, todayInVietnam } from "@/lib/date";
import type { Budget, BudgetPeriod } from "./types";

/** Ngày bắt đầu gợi ý: đầu kỳ hiện tại, để không sót các khoản đã chi từ đầu kỳ. */
export function suggestedStart(period: BudgetPeriod, today: string = todayInVietnam()): string {
  const { week, month } = dateRanges(today);
  return { WEEKLY: week.from, MONTHLY: month.from, YEARLY: `${today.slice(0, 4)}-01-01`, CUSTOM: today }[period];
}

export type BudgetStatus = "CURRENT" | "UPCOMING" | "ENDED";

export function statusOf({ currentPeriod, startDate }: Budget, today: string = todayInVietnam()): BudgetStatus {
  if (currentPeriod) return "CURRENT";
  return startDate > today ? "UPCOMING" : "ENDED";
}
