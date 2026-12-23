import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api-client";
import { REPORTS_KEY } from "./keys";
import type { OverviewRange } from "./range";
import type { Overview } from "./types";

/** Giữ số liệu cũ trên màn hình trong lúc tải khoảng thời gian khác. */
export function useOverview(range: OverviewRange) {
  return useQuery({
    queryKey: [...REPORTS_KEY, "overview", range],
    queryFn: ({ signal }) => api.get<Overview>("/reports/overview", { query: range, signal }),
    placeholderData: keepPreviousData,
  });
}
