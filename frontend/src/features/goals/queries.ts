import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { REPORTS_KEY } from "@/features/reports/keys";
import { TRANSACTIONS_KEY } from "@/features/transactions/keys";
import { WALLETS_KEY } from "@/features/wallets/queries";
import { goalsApi } from "./api";
import { GOALS_KEY } from "./keys";
import type { ContributionDirection, SaveContribution, UpdateGoal } from "./types";

const LIST_KEY = [...GOALS_KEY, "list"];

export function useGoals({ enabled = true }: { enabled?: boolean } = {}) {
  return useQuery({ queryKey: LIST_KEY, queryFn: ({ signal }) => goalsApi.list(signal), enabled });
}

export function useGoal(id: number) {
  return useQuery({ queryKey: [...GOALS_KEY, "detail", id], queryFn: ({ signal }) => goalsApi.get(id, signal) });
}

/** Giữ trang cũ trên màn hình trong lúc tải trang mới. */
export function useContributions(goalId: number, page: number) {
  return useQuery({
    queryKey: [...GOALS_KEY, "contributions", goalId, page],
    queryFn: ({ signal }) => goalsApi.contributions(goalId, page, signal),
    placeholderData: keepPreviousData,
  });
}

/** Mục tiêu, ví và giao dịch luôn đổi cùng nhau: góp tiền là một giao dịch, tạo mục tiêu có thể tạo ví. */
function useGoalMutation<T, R>(mutationFn: (input: T) => Promise<R>) {
  const client = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => {
      for (const queryKey of [GOALS_KEY, WALLETS_KEY, TRANSACTIONS_KEY, REPORTS_KEY]) client.invalidateQueries({ queryKey });
    },
  });
}

export const useCreateGoal = () => useGoalMutation(goalsApi.create);
export const useUpdateGoal = (id: number) => useGoalMutation((goal: UpdateGoal) => goalsApi.update(id, goal));
export const useCompleteGoal = () => useGoalMutation(goalsApi.complete);
export const useContribute = (id: number, direction: ContributionDirection) =>
  useGoalMutation((contribution: SaveContribution) => (direction === "DEPOSIT" ? goalsApi.deposit : goalsApi.withdraw)(id, contribution));

export function useDeleteGoal() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: goalsApi.delete,
    onSuccess: () => {
      for (const queryKey of [LIST_KEY, WALLETS_KEY, TRANSACTIONS_KEY]) client.invalidateQueries({ queryKey });
      // Trang chi tiết đang mở sắp chuyển đi; tải lại lúc này chỉ nhận lỗi 404
      client.invalidateQueries({ queryKey: GOALS_KEY, refetchType: "none" });
    },
  });
}
