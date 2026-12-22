import type { WalletType } from "@/features/wallets/types";

export type TransactionType = "INCOME" | "EXPENSE" | "TRANSFER" | "ADJUSTMENT";
type WalletRef = { id: number; name: string; type: WalletType };

export type Transaction = {
  id: number;
  type: TransactionType;
  wallet: WalletRef;
  toWallet: WalletRef | null;
  category: { id: number; name: string; icon: string; color: string; status: "ACTIVE" | "ARCHIVED" } | null;
  /** Có dấu với `ADJUSTMENT`, luôn dương với loại khác. */
  amount: string;
  title: string | null;
  displayTitle: string;
  note: string | null;
  transactionDate: string;
  isOpeningBalance: boolean;
  createdAt: string;
  updatedAt: string;
  deletedAt: string | null;
  version: number;
};

export type TransactionFilters = { walletId?: number; page?: number };
