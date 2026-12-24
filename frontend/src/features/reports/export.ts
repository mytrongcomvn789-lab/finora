import { useMutation } from "@tanstack/react-query";
import { api } from "@/lib/api-client";
import { saveFile } from "@/lib/save-file";
import { reportQuery, type ReportFilters, type ReportTab } from "./filters";

export type ExportFormat = "XLSX" | "PDF";

const REPORTS: Record<ReportTab, string> = { "income-expense": "INCOME_EXPENSE", category: "CATEGORY", "cash-flow": "CASH_FLOW", wallet: "WALLET" };

/** Tải file của đúng báo cáo và bộ lọc đang xem. */
export function useExportReport() {
  return useMutation({
    mutationFn: ({ format, filters }: { format: ExportFormat; filters: ReportFilters }) =>
      api.download("/reports/export", { query: { format, report: REPORTS[filters.tab], ...reportQuery(filters) } }),
    onSuccess: saveFile,
  });
}
