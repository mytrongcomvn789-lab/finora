import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { settingsApi } from "./api";
import type { EditableSettings, Settings } from "./types";

export const SETTINGS_KEY = ["settings"];

export function useSettings() {
  return useQuery({ queryKey: SETTINGS_KEY, queryFn: ({ signal }) => settingsApi.get(signal), staleTime: 5 * 60_000 });
}

/**
 * Lưu một phần cài đặt và áp dụng ngay, không chờ backend. API nhận cả bộ cài đặt, nên các lần lưu chạy lần lượt
 * (`scope`) và lấy giá trị mới nhất lúc gửi; nhờ đó bấm nhanh hai mục thì mục sau không đè mục trước.
 */
export function useUpdateSettings() {
  const client = useQueryClient();
  return useMutation({
    scope: { id: "settings" },
    mutationFn: (changes: Partial<EditableSettings>) => {
      const current = client.getQueryData<Settings>(SETTINGS_KEY);
      if (!current) throw new Error("Chưa tải xong cài đặt");
      return settingsApi.update({ ...current, ...changes });
    },
    onMutate: async (changes) => {
      await client.cancelQueries({ queryKey: SETTINGS_KEY });
      const before = client.getQueryData<Settings>(SETTINGS_KEY);
      client.setQueryData<Settings>(SETTINGS_KEY, (current) => current && { ...current, ...changes });
      return { before };
    },
    onError: (_error, changes, context) => {
      const before = context?.before;
      if (!before) return;
      // Chỉ trả lại các mục của lần lưu này, vì có thể mục khác vừa được đổi
      const previous = Object.fromEntries(Object.keys(changes).map((key) => [key, before[key as keyof Settings]]));
      client.setQueryData<Settings>(SETTINGS_KEY, (current) => current && { ...current, ...previous });
    },
  });
}
