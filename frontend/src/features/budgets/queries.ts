import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { REPORTS_KEY } from "@/features/reports/keys";
import { budgetsApi } from "./api";
import { BUDGETS_KEY } from "./keys";
import type { SaveBudget } from "./types";

export function useBudgets() {
  return useQuery({ queryKey: [...BUDGETS_KEY, "list"], queryFn: ({ signal }) => budgetsApi.list(signal) });
}

export function useBudget(id: number) {
  return useQuery({ queryKey: [...BUDGETS_KEY, "detail", id], queryFn: ({ signal }) => budgetsApi.get(id, signal) });
}

function useBudgetMutation<T, R>(mutationFn: (input: T) => Promise<R>) {
  const client = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => {
      client.invalidateQueries({ queryKey: BUDGETS_KEY });
      // Trang tổng quan có khối tiến độ ngân sách
      client.invalidateQueries({ queryKey: REPORTS_KEY });
    },
  });
}

export const useCreateBudget = () => useBudgetMutation(budgetsApi.create);
export const useUpdateBudget = (id: number) => useBudgetMutation((budget: SaveBudget & { version: number }) => budgetsApi.update(id, budget));
export const useDeleteBudget = () => useBudgetMutation(budgetsApi.delete);
