export const WALLET_TYPES = ["CASH", "BANK", "E_WALLET", "SAVINGS", "OTHER"] as const;
export type WalletType = (typeof WALLET_TYPES)[number];

export type Wallet = {
  id: number;
  name: string;
  type: WalletType;
  description: string | null;
  currency: string;
  initialBalance: string;
  currentBalance: string;
  status: "ACTIVE" | "ARCHIVED";
  linkedGoalId: number | null;
  isNegative: boolean;
  createdAt: string;
  updatedAt: string;
  archivedAt: string | null;
  version: number;
};

/** `totalBalance` luôn là tổng các ví đang hoạt động. */
export type WalletList = { items: Wallet[]; totalBalance: string };

export type SaveWallet = { name: string; type: WalletType; description: string; initialBalance: string };
export type Adjustment = { clientRequestId: string; actualBalance: string; note: string };
