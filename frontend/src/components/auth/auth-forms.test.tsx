import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";
import { authApi } from "@/features/auth/api";
import type { CurrentUser } from "@/features/auth/types";
import { ApiError } from "@/lib/api-client";
import * as navigation from "@/lib/navigation";
import { ForgotPasswordForm } from "./forgot-password-form";
import { LoginForm } from "./login-form";
import { RegisterForm } from "./register-form";
import { ResetPasswordForm } from "./reset-password-form";

const type = (label: string, value: string) => fireEvent.change(screen.getByLabelText(label), { target: { value } });
const submit = (name: string) => fireEvent.click(screen.getByRole("button", { name }));
const show = (form: React.ReactNode) => render(<QueryClientProvider client={new QueryClient()}>{form}</QueryClientProvider>);

let openPage: ReturnType<typeof vi.spyOn>;
beforeEach(() => {
  openPage = vi.spyOn(navigation, "openPage").mockImplementation(() => {});
});

function fillRegister() {
  type("Họ và tên", "An");
  type("Email", "an@example.com");
  type("Mật khẩu", "matkhau123");
  type("Xác nhận mật khẩu", "matkhau123");
}

it("để trống thì báo dưới từng ô và không gọi API", async () => {
  const login = vi.spyOn(authApi, "login");
  show(<LoginForm />);
  submit("Đăng nhập");
  expect(await screen.findByText("Vui lòng nhập email")).toBeInTheDocument();
  const email = screen.getByLabelText("Email");
  expect(email).toHaveAttribute("aria-invalid", "true");
  expect(email).toHaveAccessibleDescription("Vui lòng nhập email");
  expect(login).not.toHaveBeenCalled();
});

it("sai mật khẩu thì báo ở đầu form và cho thử lại", async () => {
  vi.spyOn(authApi, "login").mockRejectedValue(new ApiError(401, "INVALID_CREDENTIALS", "Email hoặc mật khẩu không đúng"));
  show(<LoginForm />);
  type("Email", "an@example.com");
  type("Mật khẩu", "sai");
  submit("Đăng nhập");
  expect(await screen.findByRole("alert")).toHaveTextContent("Email hoặc mật khẩu không đúng");
  await waitFor(() => expect(screen.getByRole("button", { name: "Đăng nhập" })).toBeEnabled());
  expect(openPage).not.toHaveBeenCalled();
});

it("đăng nhập đúng thì mở trang tổng quan và khoá nút trong lúc chuyển trang", async () => {
  vi.spyOn(authApi, "login").mockResolvedValue({} as CurrentUser);
  show(<LoginForm />);
  type("Email", "an@example.com");
  type("Mật khẩu", "matkhau123");
  submit("Đăng nhập");
  await waitFor(() => expect(openPage).toHaveBeenCalledWith(`${window.location.origin}/dashboard`));
  expect(screen.getByRole("button", { name: "Đăng nhập" })).toBeDisabled();
});

it("email đã đăng ký thì báo dưới ô email", async () => {
  vi.spyOn(authApi, "register").mockRejectedValue(new ApiError(409, "EMAIL_ALREADY_USED", "Email đã được đăng ký"));
  show(<RegisterForm />);
  fillRegister();
  submit("Tạo tài khoản");
  await waitFor(() => expect(screen.getByLabelText("Email")).toHaveAccessibleDescription("Email đã được đăng ký"));
  expect(screen.queryByRole("alert")).not.toBeInTheDocument();
});

it("lỗi từng ô từ backend hiện đúng ô, lỗi lạ hiện ở đầu form", async () => {
  vi.spyOn(authApi, "register").mockRejectedValue(
    new ApiError(400, "VALIDATION_FAILED", "Vui lòng kiểm tra lại", [
      { field: "password", code: "NEW_PASSWORD", message: "Mật khẩu yếu" },
      { field: "khac", code: "X", message: "Lỗi lạ" },
    ]),
  );
  show(<RegisterForm />);
  fillRegister();
  submit("Tạo tài khoản");
  await waitFor(() => expect(screen.getByLabelText("Mật khẩu")).toHaveAccessibleDescription("Mật khẩu yếu"));
  expect(screen.getByRole("alert")).toHaveTextContent("Vui lòng kiểm tra lại");
});

it("nút hiện mật khẩu không gửi form", () => {
  show(<LoginForm />);
  fireEvent.click(screen.getByRole("button", { name: "Hiện mật khẩu" }));
  expect(screen.getByLabelText("Mật khẩu")).toHaveAttribute("type", "text");
  expect(screen.queryByText("Vui lòng nhập email")).not.toBeInTheDocument();
  fireEvent.click(screen.getByRole("button", { name: "Ẩn mật khẩu" }));
  expect(screen.getByLabelText("Mật khẩu")).toHaveAttribute("type", "password");
});

it("quên mật khẩu: gửi xong hiện thông điệp chung thay cho form", async () => {
  const forgot = vi.spyOn(authApi, "forgotPassword").mockResolvedValue();
  show(<ForgotPasswordForm />);
  type("Email", " an@example.com ");
  submit("Gửi liên kết");
  expect(await screen.findByRole("status")).toHaveTextContent("Nếu email này đã đăng ký");
  expect(forgot.mock.calls[0][0]).toEqual({ email: "an@example.com" });
  expect(screen.queryByLabelText("Email")).not.toBeInTheDocument();
});

it("đặt lại mật khẩu: gửi kèm token rồi về trang đăng nhập", async () => {
  const reset = vi.spyOn(authApi, "resetPassword").mockResolvedValue();
  show(<ResetPasswordForm token="abc" />);
  type("Mật khẩu mới", "matkhau456");
  type("Xác nhận mật khẩu", "matkhau456");
  submit("Lưu mật khẩu");
  await waitFor(() => expect(openPage).toHaveBeenCalledWith("/login?reset=done"));
  expect(reset.mock.calls[0][0]).toEqual({ newPassword: "matkhau456", confirmPassword: "matkhau456", token: "abc" });
});

it("đặt lại mật khẩu: thiếu token hoặc token hết hạn thì mời gửi liên kết mới", async () => {
  const { unmount } = show(<ResetPasswordForm token="" />);
  expect(screen.getByRole("link", { name: "Gửi liên kết mới" })).toHaveAttribute("href", "/forgot-password");
  unmount();

  vi.spyOn(authApi, "resetPassword").mockRejectedValue(new ApiError(400, "INVALID_RESET_TOKEN", "Liên kết sai"));
  show(<ResetPasswordForm token="cu" />);
  type("Mật khẩu mới", "matkhau456");
  type("Xác nhận mật khẩu", "matkhau456");
  submit("Lưu mật khẩu");
  expect(await screen.findByRole("link", { name: "Gửi liên kết mới" })).toBeInTheDocument();
  expect(screen.queryByLabelText("Mật khẩu mới")).not.toBeInTheDocument();
});
