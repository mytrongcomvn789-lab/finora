import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { expect, it, vi } from "vitest";
import { profileApi } from "@/features/profile/api";
import { ApiError } from "@/lib/api-client";
import { ChangePasswordForm } from "./change-password-form";
import { ProfileForm } from "./profile-form";

const USER = { id: 1, email: "an@example.com", fullName: "An", initials: "A", avatarUrl: null, createdAt: "2026-12-22T10:00:00+07:00" };
const show = (form: React.ReactNode) => render(<QueryClientProvider client={new QueryClient()}>{form}</QueryClientProvider>);
const type = (label: string, value: string) => fireEvent.change(screen.getByLabelText(label), { target: { value } });

function fillPasswords(current: string, next: string) {
  type("Mật khẩu hiện tại", current);
  type("Mật khẩu mới", next);
  type("Xác nhận mật khẩu", next);
  fireEvent.click(screen.getByRole("button", { name: "Đổi mật khẩu" }));
}

it("lưu họ tên đã cắt khoảng trắng, không gửi email", async () => {
  const update = vi.spyOn(profileApi, "update").mockResolvedValue({ ...USER, fullName: "Bình" });
  show(<ProfileForm user={USER} />);
  type("Họ và tên", " Bình ");
  fireEvent.click(screen.getByRole("button", { name: "Lưu" }));
  await waitFor(() => expect(screen.getByLabelText("Họ và tên")).toHaveValue("Bình"));
  expect(update.mock.calls[0][0]).toEqual({ fullName: "Bình" });
});

it("mật khẩu mới trùng mật khẩu cũ thì báo ngay, không gọi API", async () => {
  const change = vi.spyOn(profileApi, "changePassword");
  show(<ChangePasswordForm email={USER.email} />);
  fillPasswords("matkhau123", "matkhau123");
  expect(await screen.findByText("Mật khẩu mới phải khác mật khẩu hiện tại")).toBeInTheDocument();
  expect(change).not.toHaveBeenCalled();
});

it("sai mật khẩu hiện tại thì báo đúng ô, đổi được thì xoá trắng form", async () => {
  vi.spyOn(profileApi, "changePassword")
    .mockRejectedValueOnce(new ApiError(422, "CURRENT_PASSWORD_INCORRECT", "Mật khẩu hiện tại không đúng"))
    .mockResolvedValueOnce();
  show(<ChangePasswordForm email={USER.email} />);
  fillPasswords("sai", "matkhau456");
  await waitFor(() => expect(screen.getByLabelText("Mật khẩu hiện tại")).toHaveAccessibleDescription("Mật khẩu hiện tại không đúng"));
  fillPasswords("matkhau123", "matkhau456");
  await waitFor(() => expect(screen.getByLabelText("Mật khẩu mới")).toHaveValue(""));
});
