import type { BudgetLevel } from "@/features/budgets/types";

/** `GET /reports/overview`, API_SPECIFICATION.md §12.1. */
export type Overview = {
  from: string;
  to: string;
  totalBalance: string;
  totalIncome: string;
  totalExpense: string;
  netCashFlow: string;
  bucketUnit: BucketUnit;
  incomeExpenseSeries: IncomeExpensePoint[];
  expenseByCategory: CategoryTotal[];
  monthlyExpenseTrend: MonthlyExpense[];
  negativeWallets: { id: number; name: string; currentBalance: string }[];
  /** Kỳ hiện tại của từng ngân sách, dùng nhiều nhất trước; không theo khoảng thời gian đang chọn. */
  budgets: { budgetId: number; name: string; amount: string; spent: string; usagePercent: string; level: BudgetLevel }[];
};

export type BucketUnit = "DAY" | "MONTH";
/** `bucket` là ngày, hoặc ngày 1 của tháng. */
export type IncomeExpensePoint = { bucket: string; income: string; expense: string };
export type CategoryTotal = { categoryId: number; name: string; color: string; icon: string; total: string; percent: string };
/** `GET /reports/wallet`, API_SPECIFICATION.md §12.5. Tổng vào, tổng ra và bút toán thêm ở G6-8. */
export type WalletReport = { from: string; to: string; openingBalance: string; closingBalance: string; balanceSeries: DailyBalance[] };
/** Số dư cuối ngày. */
export type DailyBalance = { date: string; balance: string };
/** `month` dạng `2026-07`. */
export type MonthlyExpense = { month: string; expense: string };
