import { QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";
import { createQueryClient } from "@/lib/query-client";
import { KpiCard } from "./kpi-card";

beforeEach(() => void vi.stubGlobal("fetch", vi.fn(() => new Promise(() => {}))));
const show = (props: React.ComponentProps<typeof KpiCard>) =>
  render(<QueryClientProvider client={createQueryClient()}><KpiCard {...props} /></QueryClientProvider>);

it.each([
  ["8350000.00", true, "+8.350.000\u00a0₫"],
  ["-200000.00", true, "\u2212200.000\u00a0₫"],
  ["0.00", true, "0\u00a0₫"],
  ["8350000.00", false, "8.350.000\u00a0₫"],
])("%s, thêm dấu: %s → %s", (value, signed, shown) => {
  show({ label: "Dòng tiền ròng", value, signed, hint: "Thu nhập trừ chi tiêu" });
  expect(screen.getByRole("region", { name: "Dòng tiền ròng" }).querySelector("span")?.textContent).toBe(shown);
  expect(screen.getByText("Thu nhập trừ chi tiêu")).toBeVisible();
});
