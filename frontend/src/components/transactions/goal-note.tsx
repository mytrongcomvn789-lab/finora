"use client";

import { FormNotice } from "@/components/common/form-field";
import { useGoals } from "@/features/goals/queries";
import type { Wallet } from "@/features/wallets/types";
import { vi } from "@/messages/vi";

/** Chuyển tiền vào hoặc ra ví của mục tiêu được ghi nhận là góp hoặc rút, nên nói trước cho người dùng biết. */
export function GoalNote({ wallets, sourceId, targetId }: { wallets: Wallet[]; sourceId: number | null; targetId: number | null }) {
  const goalOf = (walletId: number | null) => wallets.find(({ id }) => id === walletId)?.linkedGoalId ?? null;
  const links = ([["WITHDRAWAL", goalOf(sourceId)], ["DEPOSIT", goalOf(targetId)]] as const).filter(([, goalId]) => goalId !== null);
  const goals = useGoals({ enabled: links.length > 0 });
  const notes = sourceId === targetId ? [] : links.flatMap(([direction, goalId]) => {
    const goal = goals.data?.find(({ id }) => id === goalId);
    return goal ? [vi.goals.transferNote[direction](goal.name)] : [];
  });
  return notes.length > 0 ? <FormNotice>{notes.join(" ")}</FormNotice> : null;
}
