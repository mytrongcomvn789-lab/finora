import { useMutation, useQuery } from "@tanstack/react-query";
import { afterLoginUrl, openPage } from "@/lib/navigation";
import { authApi } from "./api";

export const CURRENT_USER_KEY = ["current-user"];

/** Chưa đăng nhập hoặc phiên hết hạn thì api-client tự chuyển về trang đăng nhập. */
export function useCurrentUser() {
  return useQuery({ queryKey: CURRENT_USER_KEY, queryFn: ({ signal }) => authApi.me(signal), staleTime: 5 * 60_000 });
}

const openRequestedPage = () => openPage(afterLoginUrl(new URLSearchParams(window.location.search).get("next")));

export function useLogin() {
  return useMutation({ mutationFn: authApi.login, onSuccess: openRequestedPage });
}

/** Đăng ký xong backend đăng nhập luôn. */
export function useRegister() {
  return useMutation({ mutationFn: authApi.register, onSuccess: openRequestedPage });
}

export function useForgotPassword() {
  return useMutation({ mutationFn: authApi.forgotPassword });
}

/** Đặt lại mật khẩu xong phải đăng nhập lại; trang đăng nhập báo là đã đổi thành công. */
export function useResetPassword() {
  return useMutation({ mutationFn: authApi.resetPassword, onSuccess: () => openPage("/login?reset=done") });
}

export function useLogout() {
  return useMutation({ mutationFn: authApi.logout, onSuccess: () => openPage("/login") });
}
