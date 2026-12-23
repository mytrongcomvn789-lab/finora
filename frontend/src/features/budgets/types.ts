import type { Category } from "@/features/categories/types";

/** API_SPECIFICATION.md §8. */
export const BUDGET_PERIODS = ["WEEKLY", "MONTHLY", "YEARLY", "CUSTOM"] as const;
export type BudgetPeriod = (typeof BUDGET_PERIODS)[number];
export type BudgetLevel = "NORMAL" | "NEAR_LIMIT" | "EXCEEDED";

export type PeriodUsage = {
  periodStart: string;
  periodEnd: string;
  spent: string;
  /** Âm khi đã chi quá ngân sách. */
  remaining: string;
  usagePercent: string;
  level: BudgetLevel;
};

export type Budget = {
  id: number;
  name: string;
  /** `null` là ngân sách cho tổng chi tiêu. */
  category: Pick<Category, "id" | "name" | "icon" | "color" | "status"> | null;
  amount: string;
  period: BudgetPeriod;
  startDate: string;
  endDate: string | null;
  isActive: boolean;
  /** `null` khi ngân sách chưa bắt đầu hoặc đã kết thúc. */
  currentPeriod: PeriodUsage | null;
  createdAt: string;
  updatedAt: string;
  version: number;
};

/** `history`: các kỳ đã qua, mới nhất trước. */
export type BudgetDetail = Budget & { history: PeriodUsage[] };

export type SaveBudget = {
  name: string;
  categoryId: number | null;
  amount: string;
  period: BudgetPeriod;
  startDate: string;
  endDate: string | null;
};
