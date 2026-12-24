import type { BudgetLevel } from "@/features/budgets/types";
import type { TransactionType } from "@/features/transactions/types";
import type { PageResponse } from "@/lib/page";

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
/** `GET /reports/income-expense`, §12.2. */
export type IncomeExpenseReport = {
  from: string;
  to: string;
  groupBy: BucketUnit;
  totalIncome: string;
  totalExpense: string;
  netCashFlow: string;
  series: (IncomeExpensePoint & { net: string })[];
};
/** `GET /reports/category`, §12.3. Xếp từ lớn tới nhỏ. */
export type CategoryReport = {
  from: string;
  to: string;
  categoryType: "INCOME" | "EXPENSE";
  total: string;
  items: (CategoryTotal & { status: "ACTIVE" | "ARCHIVED"; transactionCount: number })[];
};
/** `GET /reports/cash-flow`, §12.4. */
export type CashFlowReport = { from: string; to: string; groupBy: BucketUnit; series: CashFlowPoint[] };
export type CashFlowPoint = IncomeExpensePoint & { net: string; cumulativeNet: string };
/** `GET /reports/wallet`, §12.5. `byType` có dấu theo ví này; `totalOut` là số dương. */
export type WalletReport = {
  from: string;
  to: string;
  openingBalance: string;
  closingBalance: string;
  totalIn: string;
  totalOut: string;
  byType: Partial<Record<TransactionType, string>>;
  balanceSeries: DailyBalance[];
  entries: PageResponse<WalletEntry>;
};
/** `amount` âm là tiền ra khỏi ví; `balanceAfter` là số dư ngay sau giao dịch đó. */
export type WalletEntry = { transactionId: number; date: string; type: TransactionType; displayTitle: string; amount: string; balanceAfter: string };
/** Số dư cuối ngày. */
export type DailyBalance = { date: string; balance: string };
/** `month` dạng `2026-07`. */
export type MonthlyExpense = { month: string; expense: string };
