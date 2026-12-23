import { api } from "@/lib/api-client";
import type { PageResponse } from "@/lib/page";
import type { Contribution, ContributionResult, CreateGoal, Goal, SaveContribution, UpdateGoal } from "./types";

export const goalsApi = {
  list: (signal?: AbortSignal) => api.get<Goal[]>("/savings-goals", { signal }),
  get: (id: number, signal?: AbortSignal) => api.get<Goal>(`/savings-goals/${id}`, { signal }),
  create: (goal: CreateGoal) => api.post<Goal>("/savings-goals", goal),
  update: (id: number, goal: UpdateGoal) => api.put<Goal>(`/savings-goals/${id}`, goal),
  complete: (id: number) => api.post<Goal>(`/savings-goals/${id}/complete`),
  delete: (id: number) => api.delete<void>(`/savings-goals/${id}`),
  contributions: (id: number, page: number, signal?: AbortSignal) =>
    api.get<PageResponse<Contribution>>(`/savings-goals/${id}/contributions`, { query: { page }, signal }),
  deposit: (id: number, { walletId, ...body }: SaveContribution) =>
    api.post<ContributionResult>(`/savings-goals/${id}/contributions`, { ...body, sourceWalletId: walletId }),
  withdraw: (id: number, { walletId, ...body }: SaveContribution) =>
    api.post<ContributionResult>(`/savings-goals/${id}/withdrawals`, { ...body, destinationWalletId: walletId }),
};
