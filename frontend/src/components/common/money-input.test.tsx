import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen } from "@testing-library/react";
import { useState } from "react";
import { beforeEach, expect, it, vi } from "vitest";
import { settingsApi } from "@/features/settings/api";
import { MoneyInput } from "./money-input";

const onChange = vi.fn();
function Field({ initial, allowNegative }: { initial: string; allowNegative: boolean }) {
  const [value, setValue] = useState(initial);
  return <MoneyInput aria-label="Số tiền" value={value} allowNegative={allowNegative} onChange={(next) => { onChange(next); setValue(next); }} />;
}
function show(initial = "", allowNegative = false) {
  render(<QueryClientProvider client={new QueryClient()}><Field initial={initial} allowNegative={allowNegative} /></QueryClientProvider>);
  return screen.getByLabelText<HTMLInputElement>("Số tiền");
}
const type = (input: HTMLInputElement, value: string, caret: number) => fireEvent.change(input, { target: { value, selectionStart: caret, selectionEnd: caret } });
const paste = (input: HTMLInputElement, text: string) => fireEvent.paste(input, { clipboardData: { getData: () => text } });

beforeEach(() => {
  onChange.mockReset();
  vi.spyOn(settingsApi, "get").mockReturnValue(new Promise(() => {}));
});

it("nhóm nghìn khi gõ, giá trị trả ra chỉ có chữ số", () => {
  const input = show("125000");
  type(input, "125.0000", 8);
  expect(input).toHaveValue("1.250.000");
  expect(onChange).toHaveBeenLastCalledWith("1250000");
});

it("gõ ở giữa thì con trỏ không nhảy về cuối", () => {
  const input = show("125000");
  type(input, "1925.000", 2);
  expect(input).toHaveValue("1.925.000");
  expect(input.selectionStart).toBe(3);
});

it("dán số có định dạng thì nhận, dán số mơ hồ thì giữ nguyên", () => {
  const input = show("5");
  paste(input, "1.250.000 ₫");
  expect(input).toHaveValue("1.250.000");
  paste(input, "12.5");
  paste(input, "-300");
  expect(input).toHaveValue("1.250.000");
});

it("đổi dấu bằng nút khi cho phép số âm", () => {
  const input = show("5000", true);
  const toggle = screen.getByRole("button", { name: "Số âm" });
  fireEvent.click(toggle);
  expect(input).toHaveValue("−5.000");
  expect(toggle).toHaveAttribute("aria-pressed", "true");
  fireEvent.click(toggle);
  expect(input).toHaveValue("5.000");
});
