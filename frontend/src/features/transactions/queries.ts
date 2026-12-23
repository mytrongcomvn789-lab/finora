import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { BUDGETS_KEY } from "@/features/budgets/keys";
import { GOALS_KEY } from "@/features/goals/keys";
import { RECURRING_KEY } from "@/features/recurring/keys";
import { REPORTS_KEY } from "@/features/reports/keys";
import { WALLETS_KEY } from "@/features/wallets/queries";
import { transactionsApi } from "./api";
import { TRANSACTIONS_KEY } from "./keys";
import type { SaveTransaction, TransactionFilters } from "./types";

const LIST_KEY = [...TRANSACTIONS_KEY, "list"];

/** Giữ trang cũ trên màn hình trong lúc tải trang mới. */
export function useTransactions(filters: TransactionFilters) {
  return useQuery({
    queryKey: [...LIST_KEY, filters],
    queryFn: ({ signal }) => transactionsApi.list(filters, signal),
    placeholderData: keepPreviousData,
  });
}

/** Không giữ lại sau khi rời trang: form sửa luôn phải bắt đầu từ bản mới nhất. */
export function useTransaction(id: number) {
  return useQuery({ queryKey: [...TRANSACTIONS_KEY, "detail", id], queryFn: ({ signal }) => transactionsApi.get(id, signal), gcTime: 0 });
}

function useTransactionMutation<T, R>(mutationFn: (input: T) => Promise<R>) {
  const client = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => {
      client.invalidateQueries({ queryKey: LIST_KEY });
      client.invalidateQueries({ queryKey: WALLETS_KEY });
      client.invalidateQueries({ queryKey: BUDGETS_KEY });
      client.invalidateQueries({ queryKey: GOALS_KEY });
      client.invalidateQueries({ queryKey: REPORTS_KEY });
      // Lịch sử các kỳ cho biết giao dịch của kỳ còn hay đã xoá
      client.invalidateQueries({ queryKey: RECURRING_KEY });
    },
  });
}

export const useCreateTransaction = () => useTransactionMutation(transactionsApi.create);
export const useUpdateTransaction = (id: number) =>
  useTransactionMutation((transaction: SaveTransaction & { version: number }) => transactionsApi.update(id, transaction));
export const useDeleteTransaction = () => useTransactionMutation(transactionsApi.delete);
export const useRestoreTransaction = () => useTransactionMutation(transactionsApi.restore);
