import { api } from "@/lib/api-client";
import type { Category, SaveCategory } from "./types";

export const categoriesApi = {
  list: (signal?: AbortSignal) => api.get<Category[]>("/categories", { query: { status: "ALL" }, signal }),
  create: (category: SaveCategory) => api.post<Category>("/categories", category),
  update: (id: number, category: SaveCategory) => api.put<Category>(`/categories/${id}`, category),
  delete: (id: number) => api.delete<void>(`/categories/${id}`),
  archive: (id: number) => api.post<Category>(`/categories/${id}/archive`),
  unarchive: (id: number) => api.post<Category>(`/categories/${id}/unarchive`),
};
