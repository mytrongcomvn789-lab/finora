/** `GET /reports/overview`, API_SPECIFICATION.md §12.1. Phần `budgets` thêm ở G5-3. */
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
};

export type BucketUnit = "DAY" | "MONTH";
/** `bucket` là ngày, hoặc ngày 1 của tháng. */
export type IncomeExpensePoint = { bucket: string; income: string; expense: string };
export type CategoryTotal = { categoryId: number; name: string; color: string; icon: string; total: string; percent: string };
/** `month` dạng `2026-07`. */
export type MonthlyExpense = { month: string; expense: string };
