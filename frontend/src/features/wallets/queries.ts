import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { GOALS_KEY } from "@/features/goals/keys";
import { RECURRING_KEY } from "@/features/recurring/keys";
import { REPORTS_KEY } from "@/features/reports/keys";
import { SETTINGS_KEY } from "@/features/settings/queries";
import { TRANSACTIONS_KEY } from "@/features/transactions/keys";
import { walletsApi } from "./api";
import type { Adjustment, SaveWallet } from "./types";

export const WALLETS_KEY = ["wallets"];
const LIST_KEY = [...WALLETS_KEY, "list"];

/** Mọi ví, kể cả đã lưu trữ: số ví ít nên tải một lần rồi lọc ở giao diện. */
export function useWallets() {
  return useQuery({ queryKey: LIST_KEY, queryFn: ({ signal }) => walletsApi.list(signal) });
}

export function useWallet(id: number) {
  return useQuery({ queryKey: [...WALLETS_KEY, "detail", id], queryFn: ({ signal }) => walletsApi.get(id, signal) });
}

/** Tải lại cả khi lỗi: ví có thể vừa được đổi ở nơi khác. */
function useWalletMutation<T, R>(mutationFn: (input: T) => Promise<R>) {
  const client = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => {
      client.invalidateQueries({ queryKey: WALLETS_KEY });
      client.invalidateQueries({ queryKey: TRANSACTIONS_KEY });
      // Tiến độ mục tiêu là số dư ví tiết kiệm
      client.invalidateQueries({ queryKey: GOALS_KEY });
      client.invalidateQueries({ queryKey: RECURRING_KEY });
      client.invalidateQueries({ queryKey: REPORTS_KEY });
      // Lưu trữ ví mặc định thì backend bỏ chọn ví đó trong cài đặt
      client.invalidateQueries({ queryKey: SETTINGS_KEY });
    },
  });
}

export const useCreateWallet = () => useWalletMutation(walletsApi.create);
export const useUpdateWallet = (id: number) => useWalletMutation((wallet: SaveWallet & { version: number }) => walletsApi.update(id, wallet));
export const useAdjustBalance = (id: number) => useWalletMutation((adjustment: Adjustment) => walletsApi.adjust(id, adjustment));
export const useArchiveWallet = () => useWalletMutation(walletsApi.archive);
export const useUnarchiveWallet = () => useWalletMutation(walletsApi.unarchive);

export function useDeleteWallet() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: walletsApi.delete,
    onSuccess: () => {
      client.invalidateQueries({ queryKey: LIST_KEY });
      client.invalidateQueries({ queryKey: REPORTS_KEY });
      client.invalidateQueries({ queryKey: SETTINGS_KEY });
      // Trang chi tiết đang mở sắp chuyển đi; tải lại lúc này chỉ nhận lỗi 404
      client.invalidateQueries({ queryKey: WALLETS_KEY, refetchType: "none" });
    },
  });
}
