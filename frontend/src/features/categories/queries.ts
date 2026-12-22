import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { TRANSACTIONS_KEY } from "@/features/transactions/queries";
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
      // Giao dịch hiện tên, icon và màu của danh mục
      client.invalidateQueries({ queryKey: TRANSACTIONS_KEY });
    },
  });
}

/** Không có `id` là tạo mới. */
export const useSaveCategory = (id?: number) =>
  useCategoryMutation((category: SaveCategory) => (id === undefined ? categoriesApi.create(category) : categoriesApi.update(id, category)));
export const useDeleteCategory = () => useCategoryMutation(categoriesApi.delete);
export const useArchiveCategory = () => useCategoryMutation(categoriesApi.archive);
export const useUnarchiveCategory = () => useCategoryMutation(categoriesApi.unarchive);
