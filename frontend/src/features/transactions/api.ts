import { api } from "@/lib/api-client";
import type { PageResponse } from "@/lib/page";
import type { SaveTransaction, Transaction, TransactionFilters } from "./types";

export const transactionsApi = {
  list: (filters: TransactionFilters, signal?: AbortSignal) => api.get<PageResponse<Transaction>>("/transactions", { query: filters, signal }),
  get: (id: number, signal?: AbortSignal) => api.get<Transaction>(`/transactions/${id}`, { signal }),
  create: (transaction: SaveTransaction & { clientRequestId: string }) => api.post<Transaction>("/transactions", transaction),
  update: (id: number, transaction: SaveTransaction & { version: number }) => api.put<Transaction>(`/transactions/${id}`, transaction),
  delete: (id: number) => api.delete<{ id: number }>(`/transactions/${id}`),
  restore: (id: number) => api.post<Transaction>(`/transactions/${id}/restore`),
};
