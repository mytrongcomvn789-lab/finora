import type { Category } from "@/features/categories/types";
import type { Transaction, TransactionType } from "@/features/transactions/types";
import type { Wallet } from "@/features/wallets/types";

/** API_SPECIFICATION.md §11. */
export type RecurringType = Exclude<TransactionType, "ADJUSTMENT">;
export const FREQUENCIES = ["DAILY", "WEEKLY", "MONTHLY", "YEARLY"] as const;
export type Frequency = (typeof FREQUENCIES)[number];
export const MODES = ["AUTO", "CONFIRM"] as const;
export type RecurringMode = (typeof MODES)[number];
export type RecurringStatus = "ACTIVE" | "PAUSED" | "ENDED";

type WalletRef = Pick<Wallet, "id" | "name" | "status">;

export type RecurringRule = {
  id: number;
  name: string;
  type: RecurringType;
  amount: string;
  wallet: WalletRef;
  toWallet: WalletRef | null;
  category: Pick<Category, "id" | "name" | "icon" | "color" | "status"> | null;
  note: string | null;
  frequency: Frequency;
  mode: RecurringMode;
  startDate: string;
  endDate: string | null;
  /** Chỉ trống khi quy tắc đã kết thúc. */
  nextRunDate: string | null;
  status: RecurringStatus;
  /** Số kỳ còn xác nhận được. */
  pendingCount: number;
  createdAt: string;
  updatedAt: string;
  version: number;
};

export type SaveRule = {
  name: string;
  type: RecurringType;
  amount: string;
  walletId: number;
  toWalletId: number | null;
  categoryId: number | null;
  note: string;
  frequency: Frequency;
  mode: RecurringMode;
  startDate: string;
  endDate: string | null;
};

export type ExecutionStatus = "PENDING_CONFIRMATION" | "COMPLETED" | "SKIPPED" | "EXPIRED" | "FAILED";

export type Execution = {
  id: number;
  scheduledDate: string;
  status: ExecutionStatus;
  amount: string;
  /** Trống khi kỳ chưa có giao dịch, hoặc giao dịch đã bị xoá. */
  transactionId: number | null;
  failureReason: string | null;
  /** Từ ngày này trở đi không xác nhận được nữa. */
  expiresOn: string | null;
  processedAt: string | null;
};

export type ConfirmedExecution = { execution: Execution; transaction: Transaction };
