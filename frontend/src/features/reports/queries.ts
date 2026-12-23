import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api-client";
import { REPORTS_KEY } from "./keys";
import type { OverviewRange } from "./range";
import type { Overview, WalletReport } from "./types";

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
