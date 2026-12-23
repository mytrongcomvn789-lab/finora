import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";
import { settingsApi } from "@/features/settings/api";
import { DatePicker } from "./date-picker";

const onChange = vi.fn();
const show = (value: string) =>
  render(<QueryClientProvider client={new QueryClient()}><DatePicker label="Ngày" value={value} max="2026-12-22" onChange={onChange} /></QueryClientProvider>);
// jsdom không hiểu popover nên nội dung luôn bị coi là ẩn
const day = (name: string) => screen.getByRole("button", { name, hidden: true });

beforeEach(() => {
  onChange.mockReset();
  vi.spyOn(settingsApi, "get").mockReturnValue(new Promise(() => {}));
});

it("ngày 1 đứng đúng thứ, không chọn được ngày trong tương lai", () => {
  show("2026-12-10");
  expect(screen.getByRole("button", { name: "Ngày: 10/12/2026" })).toBeInTheDocument();
  // 01/12/2026 là thứ Ba
  expect(day("01/12/2026")).toHaveStyle({ gridColumnStart: 2 });
  expect(day("22/12/2026")).toBeEnabled();
  expect(day("23/12/2026")).toBeDisabled();
  expect(day("Tháng sau")).toBeDisabled();
  fireEvent.click(day("05/12/2026"));
  expect(onChange).toHaveBeenCalledWith("2026-12-05");
});

it("phím mũi tên đi qua tháng khác và dừng ở ngày cuối cho phép", () => {
  show("2026-12-03");
  fireEvent.keyDown(day("03/12/2026"), { key: "ArrowUp" });
  expect(day("26/11/2026")).toHaveAttribute("tabindex", "0");
  fireEvent.keyDown(day("26/11/2026"), { key: "PageDown" });
  expect(day("22/12/2026")).toHaveAttribute("tabindex", "0");
});
