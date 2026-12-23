import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";
import type { BudgetLevel } from "@/features/budgets/types";
import { settingsApi } from "@/features/settings/api";
import { ProgressBar } from "./progress-bar";

beforeEach(() => void vi.spyOn(settingsApi, "get").mockReturnValue(new Promise(() => {})));

it.each<[BudgetLevel, string, string, string, string]>([
  ["NORMAL", "35.20", "35.2", "Đã dùng 35,2%", "Đã dùng 35,2%"],
  ["NEAR_LIMIT", "85.00", "85", "Đã dùng 85%, Gần hết", "Đã dùng 85% · Gần hết"],
  ["EXCEEDED", "125.50", "100", "Đã dùng 125,5%, Vượt ngân sách", "Đã dùng 125,5% · Vượt ngân sách"],
])("mức %s: nói rõ bằng chữ, thanh không tràn", (level, percent, now, spoken, shown) => {
  render(<QueryClientProvider client={new QueryClient()}><ProgressBar label="Ăn uống" percent={percent} level={level} /></QueryClientProvider>);
  const bar = screen.getByRole("progressbar", { name: "Ăn uống" });
  expect(bar).toHaveAttribute("aria-valuenow", now);
  expect(bar).toHaveAttribute("aria-valuetext", spoken);
  expect(screen.getByText(shown)).toBeInTheDocument();
});
