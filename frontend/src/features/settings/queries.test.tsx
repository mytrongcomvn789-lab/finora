import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, renderHook, waitFor } from "@testing-library/react";
import { expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api-client";
import { settingsApi } from "./api";
import { useSettings, useUpdateSettings } from "./queries";
import type { EditableSettings, Settings } from "./types";

const DEFAULTS: Settings = {
  theme: "SYSTEM", dateFormat: "DD_MM_YYYY", numberFormat: "DOT_GROUPING", defaultWalletId: null,
  notifications: { BUDGET: true, GOAL: true, RECURRING: true },
  budgetWarningThreshold: "80.00", budgetExceededThreshold: "100.00", currency: "VND", language: "vi", timeZone: "Asia/Ho_Chi_Minh",
};

async function setUp() {
  vi.spyOn(settingsApi, "get").mockResolvedValue(DEFAULTS);
  const client = new QueryClient();
  const wrapper = ({ children }: { children: React.ReactNode }) => <QueryClientProvider client={client}>{children}</QueryClientProvider>;
  const { result } = renderHook(() => ({ settings: useSettings(), update: useUpdateSettings() }), { wrapper });
  await waitFor(() => expect(result.current.settings.data).toEqual(DEFAULTS));
  return result;
}

it("đổi nhanh hai mục: gửi lần lượt và lần sau có cả hai thay đổi", async () => {
  const sent: EditableSettings[] = [];
  const finish: (() => void)[] = [];
  vi.spyOn(settingsApi, "update").mockImplementation((values) => {
    sent.push(values);
    return new Promise((resolve) => finish.push(() => resolve({ ...DEFAULTS, ...values })));
  });
  const result = await setUp();
  act(() => {
    result.current.update.mutate({ theme: "DARK" });
    result.current.update.mutate({ numberFormat: "COMMA_GROUPING" });
  });
  await waitFor(() => expect(result.current.settings.data).toMatchObject({ theme: "DARK", numberFormat: "COMMA_GROUPING" }));
  expect(sent).toHaveLength(1);
  act(() => finish[0]());
  await waitFor(() => expect(sent).toHaveLength(2));
  expect(sent[1]).toMatchObject({ theme: "DARK", numberFormat: "COMMA_GROUPING" });
  act(() => finish[1]());
});

it("lưu lỗi thì chỉ trả lại mục bị lỗi", async () => {
  vi.spyOn(settingsApi, "update")
    .mockRejectedValueOnce(new ApiError(500, "INTERNAL_ERROR", "Hệ thống gặp lỗi"))
    .mockImplementation((values) => Promise.resolve({ ...DEFAULTS, ...values }));
  const result = await setUp();
  act(() => {
    result.current.update.mutate({ theme: "DARK" });
    result.current.update.mutate({ dateFormat: "YYYY_MM_DD" });
  });
  await waitFor(() => expect(result.current.update.isSuccess).toBe(true));
  expect(result.current.settings.data).toMatchObject({ theme: "SYSTEM", dateFormat: "YYYY_MM_DD" });
});
