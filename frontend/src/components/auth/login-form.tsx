"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { FormAlert, FormField } from "@/components/common/form-field";
import { PasswordInput } from "@/components/common/password-input";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { useLogin } from "@/features/auth/queries";
import { loginSchema, type LoginValues } from "@/features/auth/schemas";
import { showApiError } from "@/lib/form-errors";
import { useHydrated } from "@/lib/use-hydrated";
import { vi } from "@/messages/vi";

export function LoginForm() {
  const form = useForm<LoginValues>({ resolver: zodResolver(loginSchema) });
  const { errors } = form.formState;
  const login = useLogin();
  const hydrated = useHydrated();
  const submit = form.handleSubmit((values) => login.mutate(values, { onError: (error) => showApiError(form, error) }));

  // method="post": nếu form bị gửi khi JavaScript chưa chạy, mật khẩu không nằm trên thanh địa chỉ
  return (
    <form method="post" noValidate onSubmit={submit} className="flex flex-col gap-4">
      <FormAlert>{errors.root?.message}</FormAlert>
      <FormField label={vi.auth.email} error={errors.email?.message}>
        {(control) => <Input {...control} {...form.register("email")} type="email" autoComplete="email" />}
      </FormField>
      <FormField label={vi.auth.password} error={errors.password?.message}>
        {(control) => <PasswordInput {...control} {...form.register("password")} autoComplete="current-password" />}
      </FormField>
      {/* Giữ trạng thái đang xử lý tới khi trang mới mở ra */}
      <Button type="submit" disabled={!hydrated} loading={login.isPending || login.isSuccess} className="w-full">{vi.auth.login}</Button>
    </form>
  );
}
