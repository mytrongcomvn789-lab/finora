import { api } from "@/lib/api-client";
import type { PageResponse } from "@/lib/page";
import type { ConfirmedExecution, Execution, RecurringRule, SaveRule } from "./types";

const BASE = "/recurring-transactions";

export const recurringApi = {
  list: (signal?: AbortSignal) => api.get<RecurringRule[]>(BASE, { signal }),
  get: (id: number, signal?: AbortSignal) => api.get<RecurringRule>(`${BASE}/${id}`, { signal }),
  create: (rule: SaveRule) => api.post<RecurringRule>(BASE, rule),
  update: (id: number, rule: SaveRule & { version: number }) => api.put<RecurringRule>(`${BASE}/${id}`, rule),
  delete: (id: number) => api.delete<void>(`${BASE}/${id}`),
  pause: (id: number) => api.post<RecurringRule>(`${BASE}/${id}/pause`),
  resume: (id: number) => api.post<RecurringRule>(`${BASE}/${id}/resume`),
  skipNext: (id: number) => api.post<RecurringRule>(`${BASE}/${id}/skip-next`),
  executions: (id: number, page: number, signal?: AbortSignal) =>
    api.get<PageResponse<Execution>>(`${BASE}/${id}/executions`, { query: { page }, signal }),
  confirm: (id: number, executionId: number, amount: string) =>
    api.post<ConfirmedExecution>(`${BASE}/${id}/executions/${executionId}/confirm`, { amount }),
  skip: (id: number, executionId: number) => api.post<Execution>(`${BASE}/${id}/executions/${executionId}/skip`),
};
