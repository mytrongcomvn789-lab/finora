"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { FormAlert, FormField } from "@/components/common/form-field";
import { PasswordInput } from "@/components/common/password-input";
import { Button } from "@/components/ui/button";
import { useChangePassword } from "@/features/profile/queries";
import { changePasswordSchema, type ChangePasswordValues } from "@/features/profile/schemas";
import { showApiError } from "@/lib/form-errors";
import { vi } from "@/messages/vi";

const EMPTY: ChangePasswordValues = { currentPassword: "", newPassword: "", confirmPassword: "" };

export function ChangePasswordForm({ email }: { email: string }) {
  const form = useForm<ChangePasswordValues>({ resolver: zodResolver(changePasswordSchema), defaultValues: EMPTY });
  const { errors } = form.formState;
  const change = useChangePassword();
  const submit = form.handleSubmit((values) =>
    change.mutate(values, {
      onSuccess: () => {
        form.reset(EMPTY);
        toast.success(vi.profile.passwordChanged);
      },
      onError: (error) => showApiError(form, error, { CURRENT_PASSWORD_INCORRECT: "currentPassword" }),
    }));

  return (
    <form method="post" noValidate onSubmit={submit} className="flex max-w-md flex-col gap-4">
      {/* Cho trình quản lý mật khẩu biết mật khẩu mới thuộc tài khoản nào */}
      <input type="text" autoComplete="username" value={email} readOnly hidden />
      <FormAlert>{errors.root?.message}</FormAlert>
      <FormField label={vi.profile.currentPassword} error={errors.currentPassword?.message}>
        {(control) => <PasswordInput {...control} {...form.register("currentPassword")} autoComplete="current-password" />}
      </FormField>
      <FormField label={vi.auth.newPassword} hint={vi.auth.passwordHint} error={errors.newPassword?.message}>
        {(control) => <PasswordInput {...control} {...form.register("newPassword")} autoComplete="new-password" />}
      </FormField>
      <FormField label={vi.auth.confirmPassword} error={errors.confirmPassword?.message}>
        {(control) => <PasswordInput {...control} {...form.register("confirmPassword")} autoComplete="new-password" />}
      </FormField>
      <Button type="submit" loading={change.isPending} className="self-start">{vi.profile.changePassword}</Button>
    </form>
  );
}
