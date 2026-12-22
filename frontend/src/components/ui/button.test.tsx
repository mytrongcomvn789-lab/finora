import { fireEvent, render, screen } from "@testing-library/react";
import { expect, it, vi } from "vitest";
import { Button } from "./button";

it("đang xử lý thì khoá nút nhưng vẫn giữ tên", () => {
  const onClick = vi.fn();
  render(<Button loading onClick={onClick}>Lưu</Button>);
  const button = screen.getByRole("button", { name: "Lưu" });
  fireEvent.click(button);
  expect(button).toBeDisabled();
  expect(button).toHaveAttribute("aria-busy", "true");
  expect(onClick).not.toHaveBeenCalled();
});

it("mặc định không gửi form", () => {
  render(<Button>Mở</Button>);
  expect(screen.getByRole("button")).toHaveAttribute("type", "button");
});
