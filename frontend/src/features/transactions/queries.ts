import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { transactionsApi } from "./api";
import type { TransactionFilters } from "./types";

export const TRANSACTIONS_KEY = ["transactions"];

/** Giữ trang cũ trên màn hình trong lúc tải trang mới. */
export function useTransactions(filters: TransactionFilters) {
  return useQuery({
    queryKey: [...TRANSACTIONS_KEY, "list", filters],
    queryFn: ({ signal }) => transactionsApi.list(filters, signal),
    placeholderData: keepPreviousData,
  });
}
