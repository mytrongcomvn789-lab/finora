import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { BUDGETS_KEY } from "@/features/budgets/keys";
import { RECURRING_KEY } from "@/features/recurring/keys";
import { REPORTS_KEY } from "@/features/reports/keys";
import { TRANSACTIONS_KEY } from "@/features/transactions/keys";
import { categoriesApi } from "./api";
import type { SaveCategory } from "./types";

export const CATEGORIES_KEY = ["categories"];

/** Mọi danh mục, kể cả đã lưu trữ. */
export function useCategories() {
  return useQuery({ queryKey: CATEGORIES_KEY, queryFn: ({ signal }) => categoriesApi.list(signal) });
}

function useCategoryMutation<T, R>(mutationFn: (input: T) => Promise<R>) {
  const client = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => {
      client.invalidateQueries({ queryKey: CATEGORIES_KEY });
      // Giao dịch, ngân sách, định kỳ và biểu đồ hiện tên, icon và màu của danh mục
      client.invalidateQueries({ queryKey: TRANSACTIONS_KEY });
      client.invalidateQueries({ queryKey: BUDGETS_KEY });
      client.invalidateQueries({ queryKey: RECURRING_KEY });
      client.invalidateQueries({ queryKey: REPORTS_KEY });
    },
  });
}

/** Không có `id` là tạo mới. */
export const useSaveCategory = (id?: number) =>
  useCategoryMutation((category: SaveCategory) => (id === undefined ? categoriesApi.create(category) : categoriesApi.update(id, category)));
export const useDeleteCategory = () => useCategoryMutation(categoriesApi.delete);
export const useArchiveCategory = () => useCategoryMutation(categoriesApi.archive);
export const useUnarchiveCategory = () => useCategoryMutation(categoriesApi.unarchive);
