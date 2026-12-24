import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api-client";
import { reportQuery, type ReportFilters } from "./filters";
import { REPORTS_KEY } from "./keys";
import type { OverviewRange } from "./range";
import type { CashFlowReport, CategoryReport, IncomeExpenseReport, Overview, WalletReport } from "./types";

export function useWalletReport(query: { walletId: number; from: string; to: string }) {
  return useQuery({
    queryKey: [...REPORTS_KEY, "wallet", query],
    queryFn: ({ signal }) => api.get<WalletReport>("/reports/wallet", { query, signal }),
  });
}

/** Giữ số liệu cũ trên màn hình trong lúc tải khoảng thời gian khác. */
export function useOverview(range: OverviewRange) {
  return useQuery({
    queryKey: [...REPORTS_KEY, "overview", range],
    queryFn: ({ signal }) => api.get<Overview>("/reports/overview", { query: range, signal }),
    placeholderData: keepPreviousData,
  });
}

/** Các tab của trang Báo cáo; giữ số cũ trên màn hình trong lúc tải bộ lọc khác. */
function useReport<T>(name: string, query: Record<string, string | number | undefined>) {
  return useQuery({
    queryKey: [...REPORTS_KEY, name, query],
    queryFn: ({ signal }) => api.get<T>(`/reports/${name}`, { query, signal }),
    placeholderData: keepPreviousData,
  });
}

export const useIncomeExpense = (filters: ReportFilters) => useReport<IncomeExpenseReport>("income-expense", reportQuery(filters));
export const useCategoryReport = (filters: ReportFilters) => useReport<CategoryReport>("category", reportQuery(filters));
export const useCashFlow = (filters: ReportFilters) => useReport<CashFlowReport>("cash-flow", reportQuery(filters));
export const useWalletMovements = (filters: ReportFilters) => useReport<WalletReport>("wallet", { ...reportQuery(filters), page: filters.page });
