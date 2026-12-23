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

export type TransactionFilters = {
  from?: string;
  to?: string;
  type?: TransactionType[];
  walletId?: number;
  categoryId?: number;
  minAmount?: string;
  maxAmount?: string;
  q?: string;
  sort?: string;
  /** Đếm từ 0 như API. */
  page?: number;
  /** Số dòng mỗi trang; bỏ trống thì theo mặc định của API. */
  size?: number;
};

export type SaveTransaction = {
  type: TransactionType;
  walletId: number;
  toWalletId: number | null;
  categoryId: number | null;
  amount: string;
  title: string;
  note: string;
  transactionDate: string;
};
