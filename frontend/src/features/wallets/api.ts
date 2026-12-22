import type { Transaction } from "@/features/transactions/types";
import { api } from "@/lib/api-client";
import type { Adjustment, SaveWallet, Wallet, WalletList } from "./types";

export const walletsApi = {
  list: (signal?: AbortSignal) => api.get<WalletList>("/wallets", { query: { status: "ALL" }, signal }),
  get: (id: number, signal?: AbortSignal) => api.get<Wallet>(`/wallets/${id}`, { signal }),
  create: (wallet: SaveWallet) => api.post<Wallet>("/wallets", wallet),
  update: (id: number, wallet: SaveWallet & { version: number }) => api.put<Wallet>(`/wallets/${id}`, wallet),
  delete: (id: number) => api.delete<void>(`/wallets/${id}`),
  archive: (id: number) => api.post<Wallet>(`/wallets/${id}/archive`),
  unarchive: (id: number) => api.post<Wallet>(`/wallets/${id}/unarchive`),
  adjust: (id: number, adjustment: Adjustment) => api.post<Transaction>(`/wallets/${id}/adjustments`, adjustment),
};
