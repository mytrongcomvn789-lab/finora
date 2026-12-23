import type { Transaction } from "@/features/transactions/types";
import type { Wallet } from "@/features/wallets/types";

/** API_SPECIFICATION.md §9. */
export type GoalStatus = "IN_PROGRESS" | "COMPLETED" | "CANCELLED";

export type Goal = {
  id: number;
  name: string;
  description: string | null;
  targetAmount: string;
  /** Số dư của ví tiết kiệm gắn với mục tiêu. */
  currentAmount: string;
  /** Không bao giờ âm. */
  remainingAmount: string;
  /** Có thể quá 100; backend đã làm tròn xuống. */
  progressPercent: string;
  wallet: Pick<Wallet, "id" | "name" | "status">;
  startDate: string;
  targetDate: string | null;
  status: GoalStatus;
  completedAt: string | null;
  createdAt: string;
  updatedAt: string;
  version: number;
};

type GoalDetails = { name: string; description: string; targetAmount: string; startDate: string; targetDate: string | null };
/** `walletId` rỗng thì backend tạo ví tiết kiệm mới, lấy tên mục tiêu. */
export type CreateGoal = GoalDetails & { walletId: number | null };
/** Bỏ trống `status` là giữ nguyên trạng thái. */
export type UpdateGoal = GoalDetails & { version: number; status?: "IN_PROGRESS" | "CANCELLED" };

export type ContributionDirection = "DEPOSIT" | "WITHDRAWAL";

export type Contribution = {
  id: number;
  direction: ContributionDirection;
  amount: string;
  contributionDate: string;
  transactionId: number;
  /** Ví ở đầu kia: ví nguồn khi góp, ví đích khi rút. */
  counterpartWallet: Pick<Wallet, "id" | "name">;
  note: string | null;
  createdAt: string;
};

export type SaveContribution = { clientRequestId: string; walletId: number; amount: string; contributionDate: string; note: string };
export type ContributionResult = { contribution: Contribution | null; transaction: Transaction; goal: Goal };
