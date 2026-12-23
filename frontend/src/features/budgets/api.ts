import { api } from "@/lib/api-client";
import type { Budget, BudgetDetail, SaveBudget } from "./types";

export const budgetsApi = {
  list: (signal?: AbortSignal) => api.get<Budget[]>("/budgets", { signal }),
  get: (id: number, signal?: AbortSignal) => api.get<BudgetDetail>(`/budgets/${id}`, { signal }),
  create: (budget: SaveBudget) => api.post<Budget>("/budgets", budget),
  update: (id: number, budget: SaveBudget & { version: number }) => api.put<Budget>(`/budgets/${id}`, budget),
  delete: (id: number) => api.delete<void>(`/budgets/${id}`),
};
