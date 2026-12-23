import { keepPreviousData, useMutation, useQueries, useQuery, useQueryClient } from "@tanstack/react-query";
import { BUDGETS_KEY } from "@/features/budgets/keys";
import { GOALS_KEY } from "@/features/goals/keys";
import { REPORTS_KEY } from "@/features/reports/keys";
import { TRANSACTIONS_KEY } from "@/features/transactions/keys";
import { WALLETS_KEY } from "@/features/wallets/queries";
import { todayInVietnam } from "@/lib/date";
import { recurringApi } from "./api";
import { RECURRING_KEY } from "./keys";
import { pendingOf } from "./schedule";
import type { RecurringRule, SaveRule } from "./types";

const LIST_KEY = [...RECURRING_KEY, "list"];
const executionsKey = (id: number, page: number) => [...RECURRING_KEY, "executions", id, page];

export function useRecurringRules() {
  return useQuery({ queryKey: LIST_KEY, queryFn: ({ signal }) => recurringApi.list(signal) });
}

export function useRecurringRule(id: number) {
  return useQuery({ queryKey: [...RECURRING_KEY, "detail", id], queryFn: ({ signal }) => recurringApi.get(id, signal) });
}

/** Giữ trang cũ trên màn hình trong lúc tải trang mới. */
export function useExecutions(id: number, page: number) {
  return useQuery({
    queryKey: executionsKey(id, page),
    queryFn: ({ signal }) => recurringApi.executions(id, page, signal),
    placeholderData: keepPreviousData,
  });
}

/** Các kỳ đang chờ xác nhận, sắp hết hạn trước. Kỳ chờ luôn nằm trong các kỳ mới nhất nên trang đầu của lịch sử là đủ. */
export function usePendingExecutions(rules: RecurringRule[]) {
  const waiting = rules.filter(({ pendingCount }) => pendingCount > 0);
  return useQueries({
    queries: waiting.map(({ id }) => ({
      queryKey: executionsKey(id, 0),
      queryFn: ({ signal }: { signal: AbortSignal }) => recurringApi.executions(id, 0, signal),
    })),
    combine: (results) => ({
      items: pendingOf(waiting.flatMap((rule, index) => (results[index].data?.items ?? []).map((execution) => ({ rule, execution }))), todayInVietnam()),
      isPending: results.some((result) => result.isPending),
      error: results.find((result) => result.error && !result.data)?.error ?? null,
      retry: () => results.forEach((result) => result.error && void result.refetch()),
    }),
  });
}

/** Tải lại cả khi lỗi: bộ lập lịch hoặc nơi khác có thể vừa đổi quy tắc. */
function useRecurringMutation<T, R>(mutationFn: (input: T) => Promise<R>, alsoStale: string[][] = []) {
  const client = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => {
      for (const queryKey of [RECURRING_KEY, ...alsoStale]) client.invalidateQueries({ queryKey });
    },
  });
}

/** Không có `id` là tạo mới. */
export const useSaveRule = (original?: { id: number; version: number }) =>
  useRecurringMutation((rule: SaveRule) =>
    original ? recurringApi.update(original.id, { ...rule, version: original.version }) : recurringApi.create(rule));
export const usePauseRule = () => useRecurringMutation(recurringApi.pause);
export const useResumeRule = () => useRecurringMutation(recurringApi.resume);
export const useSkipNext = () => useRecurringMutation(recurringApi.skipNext);
export const useSkipExecution = (ruleId: number) => useRecurringMutation((id: number) => recurringApi.skip(ruleId, id));
/** Xác nhận là tạo giao dịch, nên mọi thứ tính từ giao dịch đều đổi theo. */
export const useConfirmExecution = (ruleId: number) =>
  useRecurringMutation(({ id, amount }: { id: number; amount: string }) => recurringApi.confirm(ruleId, id, amount),
    [TRANSACTIONS_KEY, WALLETS_KEY, BUDGETS_KEY, GOALS_KEY, REPORTS_KEY]);

export function useDeleteRule() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: recurringApi.delete,
    onSuccess: () => {
      client.invalidateQueries({ queryKey: LIST_KEY });
      // Trang chi tiết đang mở sắp chuyển đi; tải lại lúc này chỉ nhận lỗi 404
      client.invalidateQueries({ queryKey: RECURRING_KEY, refetchType: "none" });
    },
  });
}
