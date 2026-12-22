import { api } from "@/lib/api-client";
import type { PageResponse } from "@/lib/page";
import type { Transaction, TransactionFilters } from "./types";

export const transactionsApi = {
  list: (filters: TransactionFilters, signal?: AbortSignal) => api.get<PageResponse<Transaction>>("/transactions", { query: filters, signal }),
};
